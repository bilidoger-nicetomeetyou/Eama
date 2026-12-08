package com.eama.english.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eama.english.data.SavedItem
import com.eama.english.model.Cloze
import com.eama.english.model.Dialogue
import com.eama.english.ui.EamaViewModel
import com.eama.english.ui.theme.EnglishCompact
import com.eama.english.ui.theme.EnglishSentence

@Composable
fun DialogueScreen(
    vm: EamaViewModel,
    speakingId: String?,
    onSpeak: (String, String) -> Unit,
    onSpeakAll: (List<Pair<String, String>>) -> Unit,
) {
    val d = vm.dialogue
    if (d == null) {
        EmptyHint("正在生成对话…")
        return
    }
    val showZh = vm.prefs.showZh

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "${d.sceneEn}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "${d.sceneZh} · ${cefrLabel(d.cefr)} · ${d.turns.size} 个话轮",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "我扮演",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        d.roles.forEachIndexed { i, role ->
                            FilterChip(
                                selected = vm.myRoleIndex == i,
                                onClick = { vm.setMyRole(i) },
                                label = { Text(role.zh) },
                            )
                        }
                    }
                }
            }
        }

        item {
            ActionBar(
                onRegenerate = vm::regenerate,
                showZh = showZh,
                onToggleZh = { show -> vm.updatePrefs { it.copy(showZh = show) } },
                onSpeakAll = { onSpeakAll(d.turns.map { it.en to it.en }) },
            )
        }

        itemsIndexed(d.turns, key = { i, t -> "$i-${t.en}" }) { _, turn ->
            TurnBubble(
                roleZh = d.roles.getOrNull(turn.roleIndex)?.zh ?: "?",
                en = turn.en,
                zh = turn.zh,
                intent = turn.intent,
                isKey = turn.isKeyPhrase,
                isMine = turn.isMine,
                showZh = showZh,
                isSpeaking = speakingId == turn.en,
                isFavorite = vm.isFavorite(turn.en),
                onToggleFavorite = {
                    vm.toggleFavorite(
                        SavedItem(
                            id = turn.en,
                            en = turn.en,
                            zh = turn.zh,
                            tag = turn.intent,
                            scene = d.sceneZh,
                            cefr = d.cefr,
                            isDialogue = true,
                            savedAt = System.currentTimeMillis(),
                        )
                    )
                },
                onSpeak = { onSpeak(turn.en, turn.en) },
            )
        }

        item { Spacer(Modifier.height(8.dp)) }

        vm.cloze?.let { c ->
            item { SectionHeader("随堂小测") }
            item { ClozeCard(c, onNext = vm::nextCloze) }
        }

        if (d.tips.isNotEmpty()) {
            item { SectionHeader("学习要点") }
            items(d.tips) { tip ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(tip, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TurnBubble(
    roleZh: String,
    en: String,
    zh: String,
    intent: String,
    isKey: Boolean,
    isMine: Boolean,
    showZh: Boolean,
    isSpeaking: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 自己说的话用「我 · 角色」文字标注；对方的话用胶囊标签，
                // 二者只出现一次——早先这里同时渲染了 Pill 和 Text，
                // 会出现「旅客 旅客 重点句」这种重复。
                if (isMine) {
                    Text(
                        "我 · $roleZh",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Pill(roleZh)
                    Spacer(Modifier.width(6.dp))
                }
                if (isKey) {
                    Spacer(Modifier.width(6.dp))
                    Pill("重点句", warn = false)
                }
            }
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMine) 16.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 16.dp,
                ),
                color = when {
                    isSpeaking -> MaterialTheme.colorScheme.secondaryContainer
                    isMine -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.widthIn(max = 300.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        en,
                        style = if (isKey) EnglishSentence else EnglishCompact,
                        fontWeight = if (isKey) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    if (showZh) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            zh,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(
                            intent,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "朗读",
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                            Icon(
                                if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "收藏",
                                modifier = Modifier.size(17.dp),
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClozeCard(c: Cloze, onNext: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("随堂小测 · 选词填空", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(c.zhHint, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                c.before + " ______ " + c.after,
                style = EnglishSentence,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            Text("选项", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            // 选项纵列，避免四五个按钮在窄屏挤成多行导致误触
            Column {
                c.options.forEach { opt ->
                    Spacer(Modifier.height(6.dp))
                    val correct = opt == c.answer
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                if (correct) "$opt  ✓" else opt,
                                fontWeight = if (correct) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "正确答案：${c.answer}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            AssistChip(onClick = onNext, label = { Text("换一道") })
        }
    }
}