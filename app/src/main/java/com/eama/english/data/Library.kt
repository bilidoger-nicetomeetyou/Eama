package com.eama.english.data

import android.content.Context
import com.eama.english.BUILTIN_ENGINE
import com.eama.english.MAX_RATE
import com.eama.english.MIN_RATE
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 一条被收藏的材料（例句或对话话轮）。 */
data class SavedItem(
    val id: String,
    val en: String,
    val zh: String,
    /** 语法点或交际意图 */
    val tag: String,
    /** 来源场景中文名 */
    val scene: String,
    /** 1=A1 … 4=B2 */
    val cefr: Int,
    val isDialogue: Boolean,
    /** 收藏时间戳，便于按时间排序 */
    val savedAt: Long,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("en", en)
        put("zh", zh)
        put("tag", tag)
        put("scene", scene)
        put("cefr", cefr)
        put("dialogue", isDialogue)
        put("savedAt", savedAt)
    }

    companion object {
        fun fromJson(o: JSONObject) = SavedItem(
            id = o.optString("id"),
            en = o.optString("en"),
            zh = o.optString("zh"),
            tag = o.optString("tag"),
            scene = o.optString("scene"),
            cefr = o.optInt("cefr", 1),
            isDialogue = o.optBoolean("dialogue"),
            savedAt = o.optLong("savedAt"),
        )
    }
}

/** 用户设置。 */
data class UserPrefs(
    /** 1=A1 2=A2 3=B1 4=B2 */
    val level: Int = 2,
    /** 语速档位，1.0 为原速 */
    val speechRate: Float = 0.85f,
    /** 收藏时是否朗读 */
    val autoSpeak: Boolean = true,
    /** 默认展示中文 */
    val showZh: Boolean = true,
    /** 选定的语音 id；为空表示用引擎默认语音。只对系统引擎有意义。 */
    val voiceId: String? = null,
    /**
     * 选定的 TTS 引擎；为空表示系统默认。
     *
     * **默认是内置引擎，不是系统默认。** 不少设备（国产机、刚刷过的机、
     * 没装 Google 服务的机）一个 TTS 引擎都没有。新装应用时若默认走系统
     * TTS，用户点任何喇叭按钮都没有声音，也不知道自己该去哪里改，
     * 只会认为这个应用是坏的。内置引擎就在安装包里，默认用它才保证
     * 「装上就能用」。
     *
     * 用户**主动**在设置里选了「系统默认」时，这个字段会被写成 null；
     * 那时读出来仍然是 null，不会被默认值覆盖。
     */
    val ttsEnginePackageName: String? = BUILTIN_ENGINE,
)

/**
 * 轻量本地存储：收藏 + 偏好。
 *
 * 刻意不引入 Room / DataStore —— 数据量很小（几十条收藏），
 * 一个 JSON 文件就够，省掉一整层依赖和数据库迁移风险。
 * 写入走「先写临时文件再改名」，避免进程被杀时留下半截 JSON。
 */
class Library private constructor(private val dir: File) {

    private val itemsFile get() = File(dir, "favorites.json")
    private val prefsFile get() = File(dir, "prefs.json")

    // ---------------------------------------------------------------- 收藏

    fun loadFavorites(): List<SavedItem> {
        val f = itemsFile
        if (!f.exists()) return emptyList()
        // 先看文件大小再读：readText() 会把整个文件塞进内存。正常情况下这个
        // 文件只有几十条，但若被换成超大文件（或从恶意备份还原）就会 OOM 崩溃。
        // 超限时当作空，宁可少数据也不要崩。
        if (f.length() > MAX_FILE_BYTES) {
            android.util.Log.w(TAG, "favorites.json 超过上限，已忽略：${f.length()} 字节")
            return emptyList()
        }
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let(SavedItem::fromJson)
            }
        }.getOrDefault(emptyList())
    }

    fun saveFavorites(items: List<SavedItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        writeAtomic(itemsFile, arr.toString())
    }

    // ---------------------------------------------------------------- 偏好

    fun loadPrefs(): UserPrefs {
        val f = prefsFile
        if (!f.exists()) return UserPrefs()
        if (f.length() > MAX_FILE_BYTES) {
            android.util.Log.w(TAG, "prefs.json 超过上限，已忽略：${f.length()} 字节")
            return UserPrefs()
        }
        return runCatching {
            val o = JSONObject(f.readText())
            UserPrefs(
                level = o.optInt("level", 2).coerceIn(1, 4),
                speechRate = o.optDouble("rate", 0.85).toFloat().coerceIn(MIN_RATE, MAX_RATE),
                autoSpeak = o.optBoolean("autoSpeak", true),
                showZh = o.optBoolean("showZh", true),
                voiceId = if (o.isNull("voiceId")) null else o.optString("voiceId"),
                ttsEnginePackageName = if (o.isNull("ttsEnginePackageName")) null else o.optString("ttsEnginePackageName"),
            )
        }.getOrDefault(UserPrefs())
    }

    fun savePrefs(p: UserPrefs) {
        writeAtomic(
            prefsFile,
            JSONObject().apply {
                put("level", p.level)
                put("rate", p.speechRate.toDouble())
                put("autoSpeak", p.autoSpeak)
                put("showZh", p.showZh)
                put("voiceId", p.voiceId ?: JSONObject.NULL)
                put("ttsEnginePackageName", p.ttsEnginePackageName ?: JSONObject.NULL)
            }.toString(),
        )
    }

    /**
 * 临时文件 + rename，保证任何时刻磁盘上的 JSON 都是完整的。
 *
 * 返回是否成功：写失败时用不含用户内容的一条 Log.w 留痕。
 * 之前这里 runCatching 之后完全吞掉异常，收藏会静默消失且毫无线索；
 * 现在既不打印用户数据（只有文件名），又不会悄无声息。
 */
    private fun writeAtomic(target: File, content: String): Boolean =
        runCatching {
            if (!dir.exists() && !dir.mkdirs()) {
                android.util.Log.w(TAG, "无法创建数据目录：${dir.path}")
                return false
            }
            val tmp = File(dir, "${target.name}.tmp")
            tmp.writeText(content)
            if (!tmp.renameTo(target)) {
                // 某些文件系统上 rename 会失败，退化成直接覆盖
                target.writeText(content)
                tmp.delete()
            }
            true
        }.getOrElse {
            android.util.Log.w(TAG, "写入 ${target.name} 失败：${it.javaClass.simpleName}")
            false
        }

    companion object {
        private const val TAG = "EamaLibrary"
        /** 单个 JSON 文件上限 4MB，远高于正常体积，用于挡住异常大文件导致的 OOM。 */
        private const val MAX_FILE_BYTES = 4L * 1024 * 1024

        @Volatile
        private var instance: Library? = null

        fun get(context: Context): Library = instance ?: synchronized(this) {
            instance ?: Library(File(context.filesDir, "eama")).also { instance = it }
        }
    }
}