package com.eama.english.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Button
import androidx.compose.ui.unit.dp
import com.eama.english.BUILTIN_ENGINE
import com.eama.english.MAX_RATE
import com.eama.english.MIN_RATE
import com.eama.english.data.SavedItem
import com.eama.english.ui.EamaViewModel
import com.eama.english.ui.theme.EnglishCompact

data class EngineInfo(val pkg: String, val label: String)

@Composable
fun LibraryScreen(
    vm: EamaViewModel,
    speakingId: String?,
    onSpeak: (String, String) -> Unit,
    onSpeakAll: (List<Pair<String, String>>) -> Unit,
    voices: List<com.eama.english.speech.Speaker.VoiceOption>,
    voicePackIsLowQuality: Boolean,
    onSelectVoice: (String?) -> Unit,
    onSelectEngine: (String?) -> Unit,
    onSpeakTest: () -> Unit,
) {
    var onlySentence by remember { mutableStateOf(false) }
    val items = vm.favorites
        .filter { !onlySentence || !it.isDialogue }
        .sortedByDescending { it.savedAt }

    val usingBuiltin = vm.prefs.ttsEnginePackageName == BUILTIN_ENGINE

    // Slider 遇到越界值会直接抛异常。prefs.json 是可以被外部改写的
    // （adb、备份还原、手工编辑），一个越界语速值就足以让进设置页即崩溃。
    val safeRate = vm.prefs.speechRate.coerceIn(MIN_RATE, MAX_RATE)

    val ctx = androidx.compose.ui.platform.LocalContext.current
    // 内置引擎排在最前：它是本应用推荐的默认项，埋在系统引擎列表末尾等于没人会点。
    val engines = remember {
        val pm = ctx.packageManager
        val i = android.content.Intent(android.speech.tts.TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
        val systemEngines = pm.queryIntentServices(i, 0)
            .map { r -> r.serviceInfo }
            .map { EngineInfo(it.packageName, it.loadLabel(pm).toString()) }
            .distinctBy { it.pkg }
            .sortedBy { it.label }
        listOf(EngineInfo(BUILTIN_ENGINE, "内置引擎（推荐）")) + systemEngines
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "已收藏 ${vm.favorites.size} 条",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "收藏保存在手机本地（应用私有目录），卸载应用即清除。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    FilterChip(
                        selected = onlySentence,
                        onClick = { onlySentence = !onlySentence },
                        label = { Text("只显示例句") },
                    )
                }
            }
        }

        item { SectionHeader("朗读设置") }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "语速 ${"%.2f".format(safeRate)}×",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = safeRate,
                        onValueChange = { v ->
                            vm.updatePrefs { it.copy(speechRate = v) }
                        },
                        valueRange = MIN_RATE..MAX_RATE,
                        steps = 7,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("默认显示中文", Modifier.weight(1f))
                        Switch(
                            checked = vm.prefs.showZh,
                            onCheckedChange = { v -> vm.updatePrefs { it.copy(showZh = v) } },
                        )
                    }
                }
            }
        }

        // 系统音色列表只在用系统引擎时才有意义：内置引擎自带音色，
        // 此时显示「未检测到英语语音包」只会让用户以为装错了。
        if (!usingBuiltin) {
            item { SectionHeader("朗读语音") }
            item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    // 语音包质量是音质的第一决定因素：系统内置的基础语音包
                    // 合成质量差，朗读时会发毛、带咔哒声，必须明确提示用户。
                    if (voicePackIsLowQuality) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    if (voices.isEmpty()) {
                                        "未检测到英语语音包"
                                    } else {
                                        "当前只有基础语音包"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "基础语音包音质较差，朗读可能出现杂音或咔哒声。" +
                                        "到「设置 → 系统 → 语言和输入法 → 文字转语音输出」" +
                                        "下载安装 English (United States) 的完整语音数据后音质会明显改善。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    if (voices.isEmpty()) {
                        Text(
                            "尚未检测到可用的英语语音包",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            "选择朗读使用的语音（音质从高到低）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Column {
                            voices.forEach { v ->
                                Spacer(Modifier.height(6.dp))
                                FilterChip(
                                    selected = vm.prefs.voiceId == v.id,
                                    onClick = {
                                        onSelectVoice(v.id)
                                        vm.updatePrefs { it.copy(voiceId = v.id) }
                                    },
                                    label = { Text(v.label) },
                                    leadingIcon = if (v.isLowQuality) null else {
                                        { Icon(Icons.Default.Star, null, Modifier.height(18.dp)) }
                                    },
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            FilterChip(
                                selected = vm.prefs.voiceId == null,
                                onClick = {
                                    onSelectVoice(null)
                                    vm.updatePrefs { it.copy(voiceId = null) }
                                },
                                label = { Text("系统默认") },
                            )
                        }
                    }
                }
            }
            }
        }

        item { SectionHeader("朗读引擎") }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("选择朗读引擎", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "内置引擎音质更好，且不依赖系统语音包；系统引擎则跟随你的系统设置。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column {
                        engines.forEach { e ->
                            Spacer(Modifier.height(6.dp))
                            FilterChip(
                                selected = vm.prefs.ttsEnginePackageName == e.pkg,
                                onClick = { onSelectEngine(e.pkg) },
                                label = { Text(e.label) },
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        FilterChip(
                            selected = vm.prefs.ttsEnginePackageName == null,
                            onClick = { onSelectEngine(null) },
                            label = { Text("系统默认") },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    // 切换引擎会重建语音服务，点了立刻生效，不需要重启。
                    Text(
                        "切换后立即生效，正在播放的声音会停止。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (usingBuiltin) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(12.dp))
                        Text("试听内置引擎", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "如果这句读得清楚、音色正常，内置引擎就已经可用了。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onSpeakTest) {
                            Text("播放示例句子")
                        }
                    }
                }
            }
        }

        item { SectionHeader("开源声明") }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp)) {
                    OpenSourceStatement()
                }
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyHint("还没有收藏。在例句或对话里点书签图标即可保存到这里。")
            }
        }

        items(items, key = { it.id }) { item ->
            FavoriteCard(
                item = item,
                isSpeaking = speakingId == item.en,
                onSpeak = { onSpeak(item.en, item.en) },
                onRemove = { vm.toggleFavorite(item) },
            )
        }

    }
}

@Composable
private fun FavoriteCard(
    item: SavedItem,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSpeaking) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(if (item.isDialogue) "对话" else "例句")
                Spacer(Modifier.width(6.dp))
                Pill(item.tag)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSpeak) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "朗读",
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "删除",
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                item.en,
                style = EnglishCompact,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                item.zh,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${item.scene} · ${cefrLabel(item.cefr)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}