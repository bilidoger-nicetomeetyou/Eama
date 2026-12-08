package com.eama.english

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eama.english.speech.Speaker
import com.eama.english.ui.EamaViewModel
import com.eama.english.ui.Tab
import com.eama.english.ui.screens.DialogueScreen
import com.eama.english.ui.screens.HomeScreen
import com.eama.english.ui.screens.LibraryScreen
import com.eama.english.ui.screens.SentenceScreen
import com.eama.english.ui.screens.SupportScreen
import com.eama.english.ui.theme.EamaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            EamaTheme {
                EamaApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EamaApp(vm: EamaViewModel = viewModel()) {
    val context = LocalContext.current

    // Speaker 的生命周期跟着 Activity：离开页面即释放，避免 TTS 常驻后台。
    // 把已保存的引擎选择传进去，构造时就按它初始化，不多连一次系统 TTS。
    val speaker = remember { Speaker(context, vm.prefs.ttsEnginePackageName) }
    var speakingId by remember { mutableStateOf<String?>(null) }
    var rate by remember { mutableStateOf(vm.prefs.speechRate) }
    var voices by remember { mutableStateOf<List<Speaker.VoiceOption>>(emptyList()) }
    var lowQualityPack by remember { mutableStateOf(false) }

    // 自愿支持页是一个独立状态而不是新 tab：它不该占掉底栏位置，
    // 也不该在用户学习途中冒出来。
    var showSupport by remember { mutableStateOf(false) }

    LaunchedEffect(speaker) {
        // Speaker 在构造时就发起了初始化，回调可能早于这里赋值。
        // 所以回调之外还要主动同步一次当前状态，否则第一次进来音色列表会是空的。
        fun syncVoiceState() {
            if (!speaker.isReady) return
            voices = speaker.englishVoices()
            lowQualityPack = speaker.needsBetterVoicePack()
            speaker.selectVoice(vm.prefs.voiceId)
        }
        speaker.onReady = { ok -> if (ok) syncVoiceState() }
        speaker.onSpeakingChange = { speakingId = it }
        syncVoiceState()
    }
    LaunchedEffect(rate) {
        speaker.rate = rate
    }
    LaunchedEffect(vm.prefs.ttsEnginePackageName) {
        speaker.setEnginePackage(vm.prefs.ttsEnginePackageName)
    }
    // 设置里改了语速，同步到 TTS
    LaunchedEffect(vm.prefs.speechRate) {
        rate = vm.prefs.speechRate
    }

    // 首次进入给一份默认材料，避免四个 tab 全是空的
    LaunchedEffect(Unit) {
        vm.ensureInitial()
    }

    // 在例句/对话页按返回键应该回到场景列表，而不是直接退出应用
    BackHandler(enabled = vm.tab != Tab.Home) {
        vm.go(Tab.Home)
    }

    // 支持页：返回优先关掉它，而不是退出应用
    BackHandler(enabled = showSupport) {
        showSupport = false
    }

    // TTS 引擎很占内存，必须随界面一起释放，否则系统会一直留着进程
    DisposableEffect(speaker) {
        onDispose {
            speaker.stop()
            speaker.release()
        }
    }

    // 设备上没有 TTS 引擎时，朗读是完全没有声音的。
    // 不给提示的话，用户只会以为按钮坏了——这里用 Snackbar 说清楚原因。
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val speakOrExplain: (String, String) -> Unit = { id, text ->
        if (speaker.isReady) {
            speaker.speak(id, text)
        } else {
            val hint = speaker.statusHint()
            scope.launch {
                snackbarHostState.showSnackbar(
                    hint ?: "语音引擎尚未就绪，请稍候再试",
                    withDismissAction = true,
                )
            }
        }
    }

    val speakAllOrExplain: (List<Pair<String, String>>) -> Unit = { items ->
        if (speaker.isReady) {
            speaker.speakSequence(items)
        } else {
            val hint = speaker.statusHint()
            scope.launch {
                snackbarHostState.showSnackbar(
                    hint ?: "语音引擎尚未就绪，请稍候再试",
                    withDismissAction = true,
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when {
                            showSupport -> "支持 Eama"
                            vm.tab == Tab.Home -> "Eama 英语学习"
                            vm.tab == Tab.Sentences -> "例句 · ${vm.selectedScene?.zh ?: ""}"
                            vm.tab == Tab.Dialogue -> "情景对话 · ${vm.selectedScene?.zh ?: ""}"
                            else -> "我的收藏"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                // 入口常驻标题栏右侧：任何页面都在，也永远不会被滚走
                actions = {
                    IconButton(onClick = { showSupport = true }) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "支持 Eama",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            // 支持页不是主流程，去掉底栏以免暗示「还有更多内容等着你」
            if (showSupport) return@Scaffold
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = vm.tab == t,
                        onClick = { vm.go(t) },
                        icon = {
                            Icon(
                                when (t) {
                                    Tab.Home -> Icons.Default.AutoAwesome
                                    Tab.Sentences -> Icons.AutoMirrored.Filled.Article
                                    Tab.Dialogue -> Icons.AutoMirrored.Filled.Chat
                                    Tab.Library -> Icons.Default.Bookmarks
                                },
                                contentDescription = t.title,
                            )
                        },
                        label = { Text(t.title) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (showSupport) {
                SupportScreen()
            } else when (vm.tab) {
                Tab.Home -> HomeScreen(vm, onOpenScene = { vm.openScene(it) })
                Tab.Sentences -> SentenceScreen(vm, speakingId, speakOrExplain, speakAllOrExplain)
                Tab.Dialogue -> DialogueScreen(vm, speakingId, speakOrExplain, speakAllOrExplain)
                Tab.Library -> LibraryScreen(
                    vm = vm,
                    speakingId = speakingId,
                    onSpeak = speakOrExplain,
                    onSpeakAll = speakAllOrExplain,
                    voices = voices,
                    voicePackIsLowQuality = lowQualityPack,
                    onSelectVoice = speaker::selectVoice,
                    onSelectEngine = { pkg ->
                        vm.updatePrefs { it.copy(ttsEnginePackageName = pkg) }
                        speaker.setEnginePackage(pkg)
                    },
                    onSpeakTest = {
                        speakOrExplain("sherpa_test", "Welcome to Eama English learning. This is a test of the built-in speech engine.")
                    },
                )
            }
        }
    }
}