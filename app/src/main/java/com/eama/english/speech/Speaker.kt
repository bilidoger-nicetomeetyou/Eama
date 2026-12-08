package com.eama.english.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.eama.english.BUILTIN_ENGINE
import com.eama.english.MAX_RATE
import com.eama.english.MIN_RATE
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 英文朗读封装。
 *
 * ## 「朗读时有咔哒声」的真正原因
 *
 * 用 logcat 抓引擎内部行为可以看到，Google TTS **每读完一条 utterance 就会
 * 停掉并重建自己的 AudioTrack**：
 *
 * ```
 * GoogleTTSServiceImpl: Synthesis request ...
 * AudioTrack: stop(110): called with 42120 frames delivered
 * AudioFlinger: createTrack_l(): mismatch between requested flags (00000008) ...
 * ```
 *
 * 每次轨道重建在输出流上都是一个断点，硬件上就听成一声「咔」。
 * 所以关键原则是：**朗读的条数越少，咔哒声越少**。
 *
 * 据此定下三条规则：
 *
 * 1. **批量朗读必须合成一条 utterance**（[speakSequence]），
 *    不能循环调 speak()。12 条例句 = 12 次轨道重建 = 12 声咔哒。
 *    逐句高亮改用 [UtteranceProgressListener.onRangeStart] 的字符偏移来还原。
 * 2. **speak() 前绝不调 stop()**。QUEUE_FLUSH 本身就会清队列，
 *    多余的 stop() 让引擎多做一次中断动作，额外一声咔哒。
 * 3. **setLanguage() 只在初始化时调一次**。换语言会让引擎重载语音数据，
 *    部分机型在加载瞬间直接输出噪声。
 *
 * 另外两个容易忽略的点：
 *
 * - **params 传 null**。手工塞 KEY_PARAM_UTTERANCE_ID / KEY_PARAM_VOLUME
 *   会覆盖引擎默认参数，某些引擎解析失败后会退化成噪声。
 *   utteranceId 用第 4 个参数传就够了。
 * - **语言不支持时要判定为不可用**。setLanguage 返回负值还硬读，
 *   出来的是含混的怪声而不是英语。
 *
 * ## 关于「噪声随语音大小变化」
 *
 * 曾怀疑是 utterance 电平削波，用 KEY_PARAM_VOLUME 压低到 0.55× 做过实验：
 * 输出 RMS 确实从 10405 降到 9065，但噪声也跟着变小——并没有消失。
 * 说明这是**乘性**噪声，压电平只能同比例压噪声，无济于事，该 hack 已移除。
 *
 * 对照实验：往同一条音频链路上灌一段 1kHz 纯正弦，录下来分析
 * HF/total 在安静段与响段的比值是 1.03x（干净，无乘性噪声），
 * 说明模拟器链路本身没问题；噪声来自 Google TTS 引擎合成的波形本身，
 * 在音频到达本应用之前就已存在。
 */
class Speaker(context: Context, initialEngine: String? = null) {

    private val appContext = context.applicationContext
    private var sherpa: SherpaTts? = null

    fun isBuiltinMode(): Boolean = enginePackageName == BUILTIN_ENGINE

    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var tts: TextToSpeech? = null
    /** TTS 回调线程与 UI 线程都会读写，加 @Volatile 保证可见性。 */
    @Volatile
    private var ready = false
    private var focusRequest: AudioFocusRequest? = null
    private var legacyFocus = false

    /**
     * 内置引擎的播放线程。
     *
     * 必须持有一个可取消的引用：换引擎、离开页面、用户点「停止」时
     * 都要能把它掐掉，否则上一段朗读会在新界面里继续出声。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var builtinJob: Job? = null

    /** 单条朗读的内容 id；批量朗读时为 null，由 range 回调驱动高亮。 */
    private var currentId: String? = null

    // ------------------------------------------------------------ 批量朗读状态

    /** 批量朗读的原文与句子起点偏移，供 onRangeStart 还原「读到第几句」。 */
    private var sequenceSentences: List<Pair<String, String>> = emptyList()
    private var sequenceOffsets: IntArray = IntArray(0)
    private var sequenceIndex = 0
    private var sequenceActive = false

    /**
 * 语速。1.0 为原速。
 *
 * 范围必须与设置页滑块一致（0.5~1.5）。以前这里夹在 0.1~1.0、滑块是
 * 0.4~1.2，两边上限对不上：用户把滑块拖到 1.15，界面显示 1.15，
 * 实际按 1.0 发音，重启读 prefs 又被夹回 1.0。同一个数字显示两种值。
 */
    var rate: Float = 0.85f
        set(value) {
            field = value.coerceIn(MIN_RATE, MAX_RATE)
            if (ready) tts?.setSpeechRate(field)
        }

    var pitch: Float = 1.0f
        set(value) {
            field = value.coerceIn(0.5f, 2.0f)
            if (ready) tts?.setPitch(field)
        }

    /** 初始化完成后回调，供 UI 决定是否显示喇叭按钮。 */
    var onReady: ((Boolean) -> Unit)? = null

    /** 当前正在朗读的内容 id，UI 用它做播放动画；停止时回传 null。 */
    var onSpeakingChange: ((String?) -> Unit)? = null

    /**
     * 回调统一在主线程发出。
     *
     * 内置引擎的初始化与播放都在后台协程里，系统 TTS 的回调来自 binder 线程。
     * 两个回调都会直接改 Compose 状态，在别的线程上写等于绕过快照的线程检查，
     * 表现为偶发的重绘丢失或状态错乱——这类问题只在真机上偶发，极难复现。
     */
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun notifyMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    /**
     * 朗读可用性。区分「引擎没装」和「引擎在但没有英语语音」——
     * 这两种情况的处置方式完全不同，必须给用户不同的指引。
     */
    enum class Status {
        /** 正在连接语音引擎。 */
        LOADING,

        /** 可以正常朗读。 */
        READY,

        /** 设备上没有任何文字转语音引擎，朗读必然没有声音。 */
        NO_ENGINE,

        /** 引擎在，但没有英语语音包。 */
        NO_ENGLISH_VOICE,
    }

    @Volatile
    var status: Status = Status.LOADING
        private set

    /** 当前状态对应的用户指引；正常时返回 null。 */
    fun statusHint(): String? = when (status) {
        Status.READY, Status.LOADING -> null
        Status.NO_ENGINE ->
            "设备上没有可用的系统语音引擎。可以在「收藏 → 朗读引擎」里切换到内置引擎，" +
                "不需要另外安装任何东西就能朗读。"
        Status.NO_ENGLISH_VOICE ->
            "系统语音引擎里没有英语语音包。可以到「设置 → 系统 → 语言和输入法 → " +
                "文字转语音输出」下载 English (United States) 语音数据，" +
                "或者在「收藏 → 朗读引擎」里改用内置引擎。"
    }

    /**
     * 一个可选语音。语音包质量直接决定朗读音质：
     * 系统内置的基础语音包合成质量低，听感发毛且带底噪；
     * 完整下载的语音包（Google TTS 的 en-US 高质量音）才干净。
     */
    data class VoiceOption(
        val id: String,
        val locale: String,
        val quality: Int,
        val networkRequired: Boolean,
    ) {
        /** 面向用户的中文质量标签。 */
        val qualityLabel: String
            get() = when (quality) {
                android.speech.tts.Voice.QUALITY_VERY_HIGH -> "极高"
                android.speech.tts.Voice.QUALITY_HIGH -> "高"
                android.speech.tts.Voice.QUALITY_NORMAL -> "普通"
                else -> "基础"
            }

        /** 是否属于「基础/低质」语音——这类是咔哒噪声的主要来源。 */
        val isLowQuality: Boolean
            get() = quality <= android.speech.tts.Voice.QUALITY_NORMAL

        /**
         * 展示用标签。
         *
         * 不能只用「地区 · 质量」：Google TTS 会同时上报
         * en-us-x-iog-local / en-us-x-iog-server / en-us-x-tpf-local，
         * 它们 locale 与 quality 完全相同，光看前两项会渲染出几个一模一样的
         * 标签，用户既分不清也选不出差别。所以这里带上 [variant]，
         * 由 [englishVoices] 在检测到同名组时填充。
         */
        val label: String
            get() = if (variant.isNullOrBlank()) "$locale · $qualityLabel"
            else "$locale · $qualityLabel · $variant"

        /** 区分同地区同质量的不同音色；为空表示该音色独一份，无需区分。 */
        var variant: String? = null
    }

    /**
     * 列出可用的英文语音，按质量从高到低排序。
     *
     * 引擎初始化之前调用会返回空列表（此时还没有连接语音服务）。
     *
     * 两件容易被忽略但实际会发生的事：
     * 1. 引擎偶尔会重复上报同一个 name，必须按 id 去重，否则用户会看到
     *    几个标签一模一样、点了还都指向同一个语音的条目。
     * 2. 不同 name 可能共用同一个「地区 + 质量」，需要给出可区分的说明。
     */
    fun englishVoices(): List<VoiceOption> {
        val engine = tts ?: return emptyList()
        return runCatching {
            engine.voices.orEmpty()
                .filter { it.locale.language == "en" }
                .map { VoiceOption(it.name, it.locale.toLanguageTag(), it.quality, it.isNetworkConnectionRequired) }
                .distinctBy { it.id }
                .sortedWith(compareByDescending<VoiceOption> { it.quality }.thenBy { it.locale }.thenBy { it.id })
                .also { disambiguate(it) }
        }.getOrDefault(emptyList())
    }

    /**
     * 给「地区 + 质量」相同的一组音色补上区分说明。
     *
     * 优先从音色名里取可读的差异标记（Google 的
     * `en-us-x-iog-local` → 引擎段 `iog`、运行段 `local`），
     * 猜不出来再退回编号，保证标签唯一。
     */
    private fun disambiguate(voices: List<VoiceOption>) {
        voices.groupBy { it.locale to it.quality }
            .filterValues { it.size > 1 }
            .forEach { (_, group) ->
                group.forEachIndexed { index, v ->
                    val parts = buildList {
                        v.engineTag()?.let { add(it) }
                        // networkRequired 是权威来源，名字里的 local/network 只作参考
                        add(v.runtimeHint())
                    }
                    v.variant = parts.joinToString(" ").takeIf { it.isNotBlank() }
                        ?: "音色 ${index + 1}"
                }
            }
    }

    /**
     * 从音色名里取出可读的引擎标识。
     *
     * Google 的命名形如 `en-us-x-sfg-local`：`sfg`/`tpc`/`tpd`/`tpf` 才是
     * 真正区分音色的部分。这里按「剔除语言与地区各段」处理，**不能**用
     * 前缀匹配——名字是小写 `en-us` 而 locale 标签是 `en-US`，
     * `removePrefix` 会失配，结果把 `en us` 也当成差异信息显示出来
     * （标签就变成了多余的「en-US · 高 · en us sfg 联网」）。
     */
    /**
     * 同名音色之间的区分说明。
     *
     * **不联网/离线之类的表述一概不写。** 应用自己没有联网能力，但语音是由
     * 系统里另一个独立的 TTS 应用发出的，它怎么取数据不由本应用决定。
     * 之前这里写「需联网 / 无需联网」，和首页「不声明任何联网权限」并排出现
     * 时自相矛盾；现在改成只讲这台设备上的事实——音色是否已下载到本地。
     * 这样用户能判断「这个音色现在点了会不会没声音」，又不涉及本应用无法
     * 兑现的网络承诺。
     */
    private fun VoiceOption.runtimeHint(): String =
        if (networkRequired) "音色未下载" else "已下载"

    private fun VoiceOption.engineTag(): String? {
        val localeParts = locale.lowercase().split('-').filter { it.isNotBlank() }.toSet()
        val tokens = id.lowercase()
            .split('-')
            .filter { it.isNotBlank() && it != "x" && it !in localeParts }
            .filterNot { it in TOKEN_HINTS }   // 运行方式改用 networkRequired 表达
        return tokens.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.uppercase() }
    }

    private val TOKEN_HINTS = mapOf(
        "local" to "本地",
        "network" to "联网",
        "server" to "云端",
    )

    /**
     * 切换到指定语音。id 为空时恢复引擎默认语音。
     *
     * 选不到就保持原样——某些引擎的 voice 列表在设置后才生效。
     */
    fun selectVoice(id: String?) {
        val engine = tts ?: return
        if (id.isNullOrBlank()) {
            runCatching { engine.voice = null }
            return
        }
        runCatching {
            val target = engine.voices.orEmpty().firstOrNull { it.name == id }
            if (target != null) engine.voice = target
        }
    }

    /**
     * 应当提醒用户去装更好的语音包。
     *
     * 两种情况都提示：可用语音全是低质（内置基础包），或者引擎一个英语语音都没报出来
     * （部分引擎在首次 setLanguage 之后才填充 voices 列表）。
     * 保守提示的代价只是一条文案，漏报的代价是用户一直听带杂音的朗读却无处可查。
     */
    fun needsBetterVoicePack(): Boolean {
        val voices = englishVoices()
        return voices.isEmpty() || voices.all { it.isLowQuality }
    }

    private var enginePackageName: String? = initialEngine

    /**
     * 朗读代次。
     *
     * 内置引擎在后台协程里播放，回调抵达时可能早已被下一次朗读取代。
     * 每次朗读自增，只有代次仍然对得上的回调才允许改动 UI 状态。
     */
    private var speakToken = 0

    /**
     * 切换朗读引擎。
     *
     * 切到内置引擎时必须先把系统 TTS 与上一轮的内置实例都关掉：
     * `OfflineTts` 持有一个 ONNX 运行时，几十 MB 常驻内存，
     * 不 release 的话每切一次设置就漏一份，反复切换直接被系统杀掉。
     */
    fun setEnginePackage(name: String?) {
        if (name == enginePackageName) return
        stopBuiltin()
        releaseSherpa()
        enginePackageName = name
        if (name == BUILTIN_ENGINE) {
            startBuiltin()
            return
        }
        initTts()
    }

    /**
     * 关掉系统 TTS，把内置引擎初始化起来。
     *
     * 初始化跑在后台协程里：模型有 24MB，在主线程建会话会卡住界面。
     */
    private fun startBuiltin() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        status = Status.LOADING
        val engine = SherpaTts(appContext)
        sherpa = engine
        scope.launch {
            try {
                engine.init()
                // 加载期间用户可能又切走了引擎，这时候不要再宣布就绪。
                if (sherpa !== engine) return@launch
                ready = true
                status = Status.READY
                notifyMain { onReady?.invoke(true) }
            } catch (e: Throwable) {
                Log.e(TAG, "内置引擎初始化失败", e)
                if (sherpa !== engine) return@launch
                engine.release()
                sherpa = null
                ready = false
                status = Status.NO_ENGINE
                notifyMain { onReady?.invoke(false) }
            }
        }
    }

    private fun releaseSherpa() {
        sherpa?.release()
        sherpa = null
    }

    private fun stopBuiltin() {
        builtinJob?.cancel()
        builtinJob = null
        sherpa?.stop()
    }

    private fun initTts() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        tts = if (enginePackageName == null) {
            TextToSpeech(appContext) { status0 -> onTtsInitResult(status0) }
        } else {
            TextToSpeech(appContext, { status0 -> onTtsInitResult(status0) }, enginePackageName!!)
        }
    }

    private fun onTtsInitResult(status0: Int) {
        if (status0 != TextToSpeech.SUCCESS) {
            // 最常见的原因：设备上一个 TTS 引擎都没装
            ready = false
            status = Status.NO_ENGINE
            notifyMain { onReady?.invoke(false) }
            return
        }
        val engine = tts ?: return

        var langResult = engine.setLanguage(Locale.US)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            langResult = engine.setLanguage(Locale.ENGLISH)
        }
        // 引擎在，但没有英语语音：硬读会出来含混怪声
        if (langResult < 0) {
            ready = false
            status = Status.NO_ENGLISH_VOICE
            notifyMain { onReady?.invoke(false) }
            return
        }

        engine.setSpeechRate(rate)
        engine.setPitch(pitch)
        engine.setAudioAttributes(speechAttributes)
        engine.setOnUtteranceProgressListener(listener)

        ready = true
        status = Status.READY
        notifyMain { onReady?.invoke(true) }
    }

    init {
        // 按用户已保存的选择初始化，而不是无脑连系统 TTS。
        // 用户选了内置引擎还先去连一次系统引擎，等于白白建一条 binder
        // 连接、再立刻 shutdown——设备上没有 TTS 引擎时还会白等一次超时。
        if (enginePackageName == BUILTIN_ENGINE) startBuiltin() else initTts()
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(id: String?) {
            if (id == SEQUENCE_ID) {
                sequenceActive = true
                sequenceIndex = 0
                notifyMain { onSpeakingChange?.invoke(sequenceSentences.getOrNull(0)?.first) }
            } else {
                currentId = id
                notifyMain { onSpeakingChange?.invoke(id) }
            }
        }

        override fun onDone(id: String?) {
            clearCurrent()
        }

        @Deprecated("Deprecated in Java")
        override fun onError(id: String?) {
            clearCurrent()
        }

        override fun onStop(id: String?, interrupted: Boolean) {
            // 被 flush 掐断时走这里而不是 onError，漏掉它 UI 高亮会卡在已停的句子上
            if (interrupted) clearCurrent()
        }

        /**
         * 逐词回调。批量朗读时靠它把字符偏移换算成「第几句」，
         * 从而在只有一条 utterance 的情况下仍然能逐句高亮。
         */
        override fun onRangeStart(id: String?, start: Int, end: Int, charCount: Int) {
            if (id != SEQUENCE_ID || !sequenceActive) return
            var idx = 0
            for (i in sequenceOffsets.indices) {
                if (start >= sequenceOffsets[i]) idx = i else break
            }
            if (idx != sequenceIndex) {
                sequenceIndex = idx
                notifyMain { onSpeakingChange?.invoke(sequenceSentences.getOrNull(idx)?.first) }
            }
        }
    }

    val isReady: Boolean get() = ready

    /**
     * 朗读一段英文。同一 id 正在朗读时视为「停止」，
     * 让同一个喇叭按钮兼作播放/停止。
     */
    fun speak(id: String, text: String) {
        if (!ready) return
        val content = text.trim()
        if (content.isEmpty()) return
        if (currentId == id && !sequenceActive) {
            stop()
            return
        }
        if (isBuiltinMode()) {
            val engine = sherpa ?: return
            requestFocus()
            resetSequence()
            stopBuiltin()
            val token = ++speakToken
            currentId = id
            notifyMain { onSpeakingChange?.invoke(id) }
            builtinJob = scope.launch {
                try {
                    engine.speak(content, rate)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Log.e(TAG, "内置引擎朗读失败", e)
                } finally {
                    // 只有「还是这次朗读」才收尾。否则用户已经点了下一句，
                    // 迟到的回调会把新那句的高亮也一起清掉。
                    if (token == speakToken) {
                        clearCurrent()
                        abandonFocus()
                    }
                }
            }
            return
        }
        val engine = tts ?: return
        requestFocus()
        resetSequence()
        currentId = id
        // 直接 FLUSH 掉上一条，不额外 stop()
        if (engine.speak(content, TextToSpeech.QUEUE_FLUSH, null, id)
            != TextToSpeech.SUCCESS
        ) {
            clearCurrent()
        }
    }

    /**
     * 按顺序连续朗读多条。
     *
     * **关键实现：把所有句子拼成一条 utterance 一次 speak() 出去。**
     *
     * 分成 N 条调用 = N 次 AudioTrack 重建 = N 声咔哒；
     * 拼成 1 条则整段只有一次轨道建立，中间靠引擎自带的句末停顿分隔，
     * 听感反而更自然（真人连读也是这样）。
     *
     * 句末标点已经在原文里，引擎会在每个句号后自动留出停顿。
     */
    fun speakSequence(items: List<Pair<String, String>>) {
        if (!ready) return
        val sentences = items.map { it.first to it.second.trim() }.filter { it.second.isNotEmpty() }
        if (sentences.isEmpty()) return
        if (isBuiltinMode()) {
            val engine = sherpa ?: return
            requestFocus()
            stopBuiltin()
            val token = ++speakToken
            sequenceSentences = sentences
            sequenceOffsets = IntArray(sentences.size)
            sequenceIndex = 0
            sequenceActive = true
            currentId = null
            // 内置引擎没有 UtteranceProgressListener，但每句的样本是我们自己
            // 拼起来的，句界位置已知——让播放线程按播放头回调即可精确高亮，
            // 不必退回「整段一起亮」这种没有进度感的做法。
            notifyMain { onSpeakingChange?.invoke(sentences.firstOrNull()?.first) }
            builtinJob = scope.launch {
                try {
                    engine.speakPieces(sentences.map { it.second }) { index ->
                        if (token != speakToken) return@speakPieces
                        sequenceIndex = index
                        notifyMain { onSpeakingChange?.invoke(sentences.getOrNull(index)?.first) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Log.e(TAG, "内置引擎批量朗读失败", e)
                } finally {
                    if (token == speakToken) {
                        clearCurrent()
                        abandonFocus()
                    }
                }
            }
            return
        }
        val engine = tts ?: return

        val builder = StringBuilder()
        val offsets = IntArray(sentences.size)
        sentences.forEachIndexed { i, (_, text) ->
            if (i > 0) builder.append(' ')
            offsets[i] = builder.length
            builder.append(text)
        }

        requestFocus()
        // FLUSH 已经会清掉正在播的内容，不要再多调一次 stop()
        if (engine.speak(builder.toString(), TextToSpeech.QUEUE_FLUSH, null, SEQUENCE_ID)
            != TextToSpeech.SUCCESS
        ) {
            clearCurrent()
            return
        }
        sequenceSentences = sentences
        sequenceOffsets = offsets
        sequenceIndex = 0
        sequenceActive = false // 真正的起始由 onStart 确认，避免高亮早于出声
        currentId = null
    }

    fun stop() {
        speakToken++
        stopBuiltin()
        tts?.stop()
        clearCurrent()
        abandonFocus()
    }

    private fun clearCurrent() {
        currentId = null
        sequenceActive = false
        sequenceSentences = emptyList()
        sequenceOffsets = IntArray(0)
        sequenceIndex = 0
        notifyMain { onSpeakingChange?.invoke(null) }
    }

    private fun resetSequence() {
        sequenceActive = false
        sequenceSentences = emptyList()
        sequenceOffsets = IntArray(0)
        sequenceIndex = 0
    }

    // ---------------------------------------------------------------- 音频焦点

    /**
     * 申请「可短暂打断并压低其他音频」的焦点。
     *
     * 不申请焦点的话，应用音乐和朗读会同时出声，听起来就是一片杂音。
     * 用 DUCK 而不是 GAIN：压低背景音乐而不是直接停掉它。
     */
    private fun requestFocus() {
        if (focusRequest != null || legacyFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(speechAttributes)
                .setOnAudioFocusChangeListener(::onFocusChange)
                .build()
            if (audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                focusRequest = request
            }
        } else {
            @Suppress("DEPRECATION")
            legacyFocus = audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun onFocusChange(change: Int) {
        // 永久或暂时失去焦点（如来电、用户按了别的播放器）就立刻闭嘴。
        // 内置引擎是自己开的 AudioTrack，不响应 tts.stop()，必须单独掐掉。
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            speakToken++
            stopBuiltin()
            tts?.stop()
            clearCurrent()
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let(audioManager::abandonAudioFocusRequest)
            focusRequest = null
        } else if (legacyFocus) {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
            legacyFocus = false
        }
    }

    private companion object {
        const val SEQUENCE_ID = "__eama_sequence__"
        const val TAG = "EamaSpeaker"

        val speechAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    fun release() {
        stop()
        abandonFocus()
        tts?.shutdown()
        tts = null
        releaseSherpa()
        scope.cancel()
        ready = false
    }
}