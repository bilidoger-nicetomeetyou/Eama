package com.eama.english.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.getOfflineTtsConfig
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

/**
 * 内置的高质量离线 TTS（sherpa-onnx + Kitten-Nano 英文模型）。
 *
 * 模型与 espeak-ng-data 全部打包在 assets 里，首次 [init] 会把 espeak 数据
 * 拷到应用私有目录（espeak-ng 只认真实文件路径，不认 assetfd），
 * 之后走本地推理，全程不依赖网络。
 */
class SherpaTts(private val context: Context) {

    private var tts: OfflineTts? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * 当前正在进行的播放。
     *
     * 取消标记和轨道都挂在**这一次播放**上，而不是挂在引擎实例上。
     * 挂在实例上的话，新旧两次播放会共用一个标记：新的一次把标记清掉，
     * 结果旧的协程以为自己没被打断，继续往一个已经没人要的轨道里写数据。
     */
    private class Playback {
        @Volatile
        var cancelled = false

        @Volatile
        var track: AudioTrack? = null
    }

    private val lock = Any()
    private var current: Playback? = null

    @Volatile
    var sampleRate: Int = 24000
        private set

    val isReady: Boolean get() = tts != null

    // ------------------------------------------------------------------ 初始化

    /**
     * 加载模型。必须在后台线程调用——这是唯一耗时较长的一步
     * （解 ONNX + 建推理会话），放主线程会卡住界面。
     */
    suspend fun init() = withContext(Dispatchers.IO) {
        if (tts != null) return@withContext
        val assets = context.assets

        // espeak-ng-data 只需要拷一次：拷一遍约 2MB（已裁掉非英语词典），
        // 每次进设置页都重拷会让「切换引擎」看起来像卡死。
        // 标记文件与模型无关，被清数据后会自动重新拷贝。
        val dataRoot = File(context.getExternalFilesDir(null) ?: context.filesDir, MODEL_DIR)
        val dataDir = File(dataRoot, ESPEAK_DIR)
        if (!File(dataRoot, COPY_MARKER).exists()) {
            copyDataDir(assets, "$MODEL_DIR/$ESPEAK_DIR")
            runCatching { File(dataRoot, COPY_MARKER).writeText("ok") }
        }

        val config: OfflineTtsConfig = getOfflineTtsConfig(
            modelDir = MODEL_DIR,
            modelName = "model.fp16.onnx",
            acousticModelName = "",
            vocoder = "",
            voices = "voices.bin",
            lexicon = "",
            dataDir = dataDir.absolutePath,
            dictDir = "",
            ruleFsts = "",
            ruleFars = "",
            isKitten = true,
            isSupertonic = false,
            durationPredictor = "",
            textEncoder = "",
            vectorEstimator = "",
            supertonicVocoder = "",
            ttsJson = "",
            unicodeIndexer = "",
            voiceStyle = "",
        )
        val engine = OfflineTts(assets, config)
        tts = engine
        sampleRate = engine.sampleRate()

        // 预热：第一次推理会把内存分配、算子选路、KV cache 都建立起来，
        // 比后续请求慢好几倍。不预热的话，用户第一次点朗读要干等一两秒，
        // 听起来就像「没反应」。
        val warmupStart = System.nanoTime()
        engine.generateWithConfig("Hello.", GenerationConfig(numSteps = STEPS))
        Log.i(
            TAG,
            "内置引擎就绪：sampleRate=$sampleRate, sid=${engine.numSpeakers()}, " +
                "预热耗时 ${(System.nanoTime() - warmupStart) / 1_000_000}ms",
        )
    }

    // ------------------------------------------------------------------ 合成 + 播放

    /** 朗读一段文本。[speed] 1.0 为原速。 */
    suspend fun speak(text: String, speed: Float = 1.0f): Int =
        speakPieces(listOf(text), speed) { }

    /**
     * 顺序朗读多句。
     *
     * ## 为什么要「合成与播放并行」
     *
     * 这个模型合成一句要 1~2 秒（取决于设备），而一句英文音频本身也就 2 秒左右。
     * 如果先全部合成完再播，点「朗读全部」之后要干等十几秒才出声；
     * 如果边合成边播、但用同一个线程顺序做，合成速度一慢就跟不上播放，
     * 句子之间会漏出空洞。
     *
     * 所以合成跑在一个独立的协程里，通过队列喂给播放线程。
     * 队列深度 3 句：足够把合成与播放的抖动互相盖住，又不会让用户
     * 读完之后还排着十几秒的队。
     *
     * ## 为什么要「拼成一条轨道」
     *
     * 逐句各开一个 AudioTrack = 逐句重建输出流 = 逐句一声咔哒。
     * 12 条例句就是 12 声。所以整段共用一个轨道，句间插一小段静音。
     *
     * ## 高亮怎么来的
     *
     * 内置引擎没有 UtteranceProgressListener，拿不到字符偏移。
     * 但每句的样本是我们自己写进去的，句界在 PCM 里的位置已知，
     * 按播放头位置就能准确知道读到第几句。句起点随消费陆续补齐，
     * 只会「晚报」不会「早报」——晚报最多差一句，早报会指错句子。
     *
     * @param onSentenceStart 读到第几句（从 0 开始）
     * @return 实际写进轨道的样本数
     */
    suspend fun speakPieces(
        pieces: List<String>,
        speed: Float = 1.0f,
        onSentenceStart: (Int) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        val engine = tts ?: return@withContext 0
        val handle = Playback()
        synchronized(lock) {
            current?.cancelled = true
            current = handle
        }

        val queue = Channel<Pair<Int, FloatArray>>(capacity = 3)
        val producer: Job = scope.async {
            try {
                pieces.forEachIndexed { index, piece ->
                    if (handle.cancelled) return@forEachIndexed
                    val text = piece.trim()
                    if (text.isEmpty()) return@forEachIndexed
                    val samples = engine
                        .generateWithConfig(text, GenerationConfig(speed = speed, numSteps = STEPS))
                        .samples
                    if (samples.isEmpty()) return@forEachIndexed
                    queue.send(index to samples)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "合成失败", e)
            } finally {
                queue.close()
            }
        }

        val track = newTrack()
        if (track == null) {
            producer.cancel()
            return@withContext 0
        }
        handle.track = track

        val starts = IntArray(pieces.size)
        var cursor = 0
        var written = 0
        var announced = -1

        fun announceUpTo(head: Int) {
            while (announced + 1 < starts.size && starts[announced + 1] in 0..head) {
                announced++
                onSentenceStart(announced)
            }
        }

        val t0 = System.nanoTime()
        try {
            track.play()
            for ((index, samples) in queue) {
                if (handle.cancelled) break
                starts[index] = cursor
                if (!writeSamples(track, toShorts(samples))) break
                if (!writeSamples(track, ShortArray(GAP_SAMPLES))) break
                cursor += samples.size + GAP_SAMPLES
                written += samples.size
                logLevel(index, samples)
                announceUpTo(track.playbackHeadPosition)
            }

            // 写完不等于播完：缓冲区里还压着最后一段，必须等播放头走满。
            // 超时按音频真实时长算，慢机也不会被误判成卡死。
            val deadlineAt = t0 + cursor * 1_000_000_000L / sampleRate + 10_000_000_000L
            while (track.playbackHeadPosition < cursor) {
                if (handle.cancelled) break
                if (System.nanoTime() > deadlineAt) {
                    Log.w(TAG, "播放超时：${track.playbackHeadPosition}/$cursor")
                    break
                }
                announceUpTo(track.playbackHeadPosition)
                try {
                    Thread.sleep(8)
                } catch (_: InterruptedException) {
                    break
                }
            }
        } catch (e: IllegalStateException) {
            // 打断时 stop() 会让阻塞中的 write 抛这个，属于正常路径。
            Log.i(TAG, "播放被中断")
        } finally {
            producer.cancel()
            runCatching { track.stop() }
            runCatching { track.release() }
            synchronized(lock) {
                if (current === handle) current = null
            }
            Log.i(
                TAG,
                "朗读结束：${pieces.size} 句 / ${"%.1f".format(cursor / sampleRate.toFloat())}s，" +
                    "耗时 ${(System.nanoTime() - t0) / 1_000_000}ms",
            )
        }
        if (handle.cancelled) 0 else written
    }

    // ------------------------------------------------------------------ 音频设备

    private fun newTrack(): AudioTrack? = runCatching {
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        // 20ms 一块：够小所以打断响应快，够大所以不会频繁进内核。
        val chunkBytes = (sampleRate / 50 * 2).coerceAtLeast(4096)
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, chunkBytes * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }.onFailure { Log.e(TAG, "创建 AudioTrack 失败", it) }.getOrNull()

    private fun toShorts(samples: FloatArray): ShortArray {
        val shorts = ShortArray(samples.size)
        for (i in samples.indices) {
            shorts[i] = (samples[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return shorts
    }

    /**
     * 把 PCM 写进轨道。缓冲区满时 write 会阻塞，返回 false 表示已被打断。
     *
     * 这里**不能**在写完之后立刻 stop()：`AudioTrack.stop()` 的语义是
     * 「丢弃所有还没播出去的缓冲」。缓冲区刚好等于数据长度时，
     * 写完其实一个样本都还没播出去，于是这一声就完全没了——
     * 合成成功、音频设备也开了，唯独没有波形流出去，日志上看不出来。
     */
    private fun writeSamples(track: AudioTrack, samples: ShortArray): Boolean {
        val chunk = (sampleRate / 50).coerceAtLeast(2048)
        var offset = 0
        while (offset < samples.size) {
            val n = track.write(samples, offset, minOf(chunk, samples.size - offset))
            if (n <= 0) return false
            offset += n
        }
        return true
    }

    /** 打印一点可观测信息：模型静默时这里是 0，是判断「模型没出声」的第一现场。 */
    private fun logLevel(index: Int, samples: FloatArray) {
        var peak = 0f
        var sum = 0.0
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
            sum += (a * a).toDouble()
        }
        val rms = sqrt(sum / samples.size)
        if (peak < 0.001f) {
            Log.w(TAG, "第 ${index + 1} 句波形几乎为静音，请检查模型文件是否完整")
        } else {
            Log.i(
                TAG,
                "第 ${index + 1} 句 ${"%.2f".format(samples.size / sampleRate.toFloat())}s " +
                    "peak=${"%.3f".format(peak)} rms=${"%.4f".format(rms)}",
            )
        }
    }

    // ------------------------------------------------------------------ 控制

    /** 立刻打断当前播放。可从任意线程调用。 */
    fun stop() {
        val handle = synchronized(lock) { current }
        handle?.cancelled = true
        handle?.track?.let { runCatching { it.stop() } }
    }

    fun release() {
        stop()
        scope.coroutineContext.cancel()
        tts?.release()
        tts = null
    }

    // ------------------------------------------------------------------ assets 拷贝

    private fun copyDataDir(assets: android.content.res.AssetManager, path: String) {
        try {
            val entries = assets.list(path)
            if (entries.isNullOrEmpty()) {
                copyFile(assets, path)
            } else {
                File(context.getExternalFilesDir(null) ?: context.filesDir, path).mkdirs()
                entries.forEach { entry ->
                    copyDataDir(assets, if (path.isEmpty()) entry else "$path/$entry")
                }
            }
        } catch (ex: Exception) {
            Log.e(TAG, "拷贝失败：$path", ex)
        }
    }

    private fun copyFile(assets: android.content.res.AssetManager, filename: String) {
        try {
            val out = File(context.getExternalFilesDir(null) ?: context.filesDir, filename)
            out.parentFile?.mkdirs()
            assets.open(filename).use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
        } catch (ex: Exception) {
            Log.e(TAG, "拷贝文件失败：$filename", ex)
        }
    }

    private companion object {
        const val TAG = "SherpaTts"
        const val MODEL_DIR = "kitten-nano-en-v0_1-fp16"
        const val ESPEAK_DIR = "espeak-ng-data"
        const val COPY_MARKER = ".espeak_copied"
        /** 句间停顿 0.18 秒。 */
        const val GAP_SAMPLES = 4320

        /**
         * 采样步数。
         *
         * 模型默认 5 步，音质最好，但代价是每句要合成 2 秒以上——
         * 一台 2017 年的机器上，12 条例句要合成 54 秒才能放出 30 秒的声音，
         * 句子之间会漏出明显的空洞，「朗读全部」等于不可用。
         *
         * 3 步在实测设备上刚好能跟上实时播放（30 秒音频 32 秒播完），
         * 听感仍然清晰。这是一次明确的**用音质换响应速度**的取舍，
         * 不是随手调的数字：换成 5 之前请先在目标机型上量一遍合成耗时。
         */
        const val STEPS = 3
    }
}
