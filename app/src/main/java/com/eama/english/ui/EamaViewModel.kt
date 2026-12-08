package com.eama.english.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eama.english.data.Library
import com.eama.english.data.SavedItem
import com.eama.english.data.UserPrefs
import com.eama.english.engine.Engine
import com.eama.english.engine.GenSpec
import com.eama.english.engine.Scenes
import com.eama.english.model.Cloze
import com.eama.english.model.Dialogue
import com.eama.english.model.GeneratedSentence
import com.eama.english.model.Scene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** 底部导航的四个目的地。 */
enum class Tab(val title: String) {
    Home("生成"),
    Sentences("例句"),
    Dialogue("对话"),
    Library("收藏"),
}

/** 例句页的筛选条件。 */
data class SentenceFilter(
    val grammar: String? = null,
    val onlyFavorites: Boolean = false,
)

class EamaViewModel(app: Application) : AndroidViewModel(app) {

    private val library = Library.get(app)

    // ---------------------------------------------------------------- 偏好
    var prefs by mutableStateOf(library.loadPrefs())
        private set

    fun updatePrefs(block: (UserPrefs) -> UserPrefs) {
        prefs = block(prefs)
        library.savePrefs(prefs)
    }

    // ---------------------------------------------------------------- 导航
    var tab by mutableStateOf(Tab.Home)
        private set

    fun go(t: Tab) {
        tab = t
    }

    /** 正在查看的场景；null 表示在场景列表页。 */
    var selectedScene by mutableStateOf<Scene?>(null)
        private set

    /**
     * 打开一个场景：生成材料并直接跳到例句页。
     *
     * 必须切 tab，否则在首页点了卡片却看不到任何变化——
     * 首页本身不展示生成结果，这是最容易踩的交互坑。
     */
    fun openScene(scene: Scene, goTo: Tab = Tab.Sentences) {
        selectedScene = scene
        tab = goTo
        nonce++
        refresh()
    }

    fun closeScene() {
        selectedScene = null
    }

    // ---------------------------------------------------------------- 生成状态
    /** 每点一次「换一批」自增，配合种子生成全新材料。 */
    private var nonce by mutableStateOf(0L)

    var sentences by mutableStateOf<List<GeneratedSentence>>(emptyList())
        private set

    var dialogue by mutableStateOf<Dialogue?>(null)
        private set

    var myRoleIndex by mutableStateOf(1)
        private set

    var cloze by mutableStateOf<Cloze?>(null)
        private set

    /** 生成中的场景 id，用于首页按钮上的 loading 态。 */
    var busySceneId by mutableStateOf<String?>(null)
        private set

    /** 最近一次生成失败的原因；成功或被新的请求取代后自动清空。 */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        errorMessage = null
    }

    // ---------------------------------------------------------------- 收藏
    var favorites by mutableStateOf(library.loadFavorites())
        private set

    private val favIds: Set<String> get() = favorites.map { it.id }.toSet()

    fun isFavorite(id: String) = id in favIds

    fun toggleFavorite(item: SavedItem) {
        val next = if (item.id in favIds) {
            favorites.filterNot { it.id == item.id }
        } else {
            listOf(item) + favorites
        }
        favorites = next
        library.saveFavorites(next)
    }

    // ---------------------------------------------------------------- 例句页
    var filter by mutableStateOf(SentenceFilter())
        private set

    fun setGrammarFilter(g: String?) {
        filter = filter.copy(grammar = if (filter.grammar == g) null else g)
    }

    var onlyFavorites by mutableStateOf(false)

    /** 当前例句页要展示的列表：先按场景/等级取素材，再套筛选。 */
    val visibleSentences: List<GeneratedSentence>
        get() {
            val base = sentences.filter { filter.grammar == null || it.grammar == filter.grammar }
            if (!onlyFavorites) return base
            // 只看收藏：按英文原句反查，语法点筛选依然生效
            val favEn = favorites.filter { !it.isDialogue }.map { it.en }.toSet()
            return base.filter { it.en in favEn }
        }

    /** 例句页可选的语法点，来自当前素材。 */
    val grammarOptions: List<String>
        get() = sentences.map { it.grammar }.distinct().sorted()

    // ---------------------------------------------------------------- 生成

    /** 首页点击「生成」：用当前等级的推荐场景预热一份材料，但留在首页。 */
    fun generateForHome() {
        val scene = recommendScene(prefs.level) ?: return
        openScene(scene, goTo = Tab.Home)
    }

    private fun recommendScene(level: Int): Scene? {
        val fit = Scenes.all.filter { it.cefr <= level + 1 }
        val pool = fit.ifEmpty { Scenes.all }
        // 用时间做种子，让「今日推荐」一天内稳定、跨天会变
        val seed = System.currentTimeMillis() / 86_400_000L
        return pool[Random(seed).nextInt(pool.size)]
    }

    /**
     * 为指定场景生成一整套材料。
     *
     * 生成是纯计算（词库 481 条 + 模板 60 条），在主线程也就几毫秒，
     * 但为了场景剧本长时不给 UI 造成掉帧，仍然切到 Default 调度器。
     */
    fun refresh() {
        val scene = selectedScene ?: return
        val level = prefs.level
        val currentNonce = nonce
        val roleIndex = myRoleIndex
        busySceneId = scene.id
        viewModelScope.launch {
            // busySceneId 必须在任何出口都复位。以前只在成功路径上清，
            // 生成一旦抛异常，那个转圈图标就会永远停在那张卡片上，
            // 而且卡片此时是 disabled 的——用户既看不到错误也点不动。
            try {
                val (newSentences, newDialogue, engine) = withContext(Dispatchers.Default) {
                    val seed = Engine.seedOf(scene.id, level, currentNonce)
                    val engine = Engine(GenSpec(scene, level, seed))
                    Triple(engine.sentences(SENTENCE_COUNT), engine.dialogue(roleIndex), engine)
                }
                if (scene.id != selectedScene?.id || currentNonce != nonce) return@launch
                sentences = newSentences
                dialogue = newDialogue
                cloze = newSentences.firstNotNullOfOrNull { engine.cloze(it) }
                errorMessage = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.e(TAG, "生成失败：${scene.id}", e)
                errorMessage = "生成失败，请点「换一批」重试"
            } finally {
                if (busySceneId == scene.id) busySceneId = null
            }
        }
    }

    /** 换一批：换种子重生成，场景和角色保持不变。 */
    fun regenerate() {
        nonce++
        refresh()
    }

    /** 切换扮演角色后重新编排对话，保证「我方」话轮落在正确的人身上。 */
    fun setMyRole(index: Int) {
        if (index !in 0 until (selectedScene?.roleCount ?: 0)) return
        myRoleIndex = index
        refresh()
    }

    /** 换一道填空题。 */
    fun nextCloze() {
        val scene = selectedScene ?: return
        val level = prefs.level
        val currentNonce = nonce
        val current = sentences
        viewModelScope.launch {
            // 保持同一批句子，只让挖空位置变化；算不出来就保留上一题，
            // 而不是把题目清空。
            val next = withContext(Dispatchers.Default) {
                val seed = Engine.seedOf(scene.id + "#cloze", level, currentNonce + clozeTweak)
                val engine = Engine(GenSpec(scene, level, seed))
                current.firstNotNullOfOrNull { engine.cloze(it) }
            } ?: return@launch
            if (currentNonce != nonce) return@launch
            cloze = next
            clozeTweak++
        }
    }

    private var clozeTweak = 0L

    /** 首页生成完成后自动挑第一个场景，避免空白页。 */
    fun ensureInitial() {
        if (selectedScene != null) return
        if (sentences.isEmpty() && dialogue == null) generateForHome()
    }

    companion object {
        const val SENTENCE_COUNT = 12
        private const val TAG = "EamaViewModel"
    }
}