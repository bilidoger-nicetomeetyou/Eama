package com.eama.english.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eama.english.ui.theme.EnglishCompact
import com.eama.english.ui.theme.EnglishSentence

/** 一行工具条：换一批 / 显示中文 / 朗读全部。
 *
 *  窄屏（360dp 及以下）上三个「图标+文字」按钮放不下，
 *  「朗读全部」会被挤成两行，所以次要按钮只留文字并强制单行。
 */
@Composable
fun ActionBar(
    onRegenerate: () -> Unit,
    showZh: Boolean,
    onToggleZh: (Boolean) -> Unit,
    onSpeakAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(onClick = onRegenerate) {
            Icon(Icons.Default.Refresh, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("换一批", maxLines = 1)
        }
        TextButton(onClick = { onToggleZh(!showZh) }) {
            Text(if (showZh) "隐藏中文" else "显示中文", maxLines = 1)
        }
        TextButton(onClick = onSpeakAll) {
            Text("朗读全部", maxLines = 1)
        }
    }
}

/** 一条例句卡片：英文、中文、生词、换一种说法。 */
@Composable
fun SentenceCard(
    en: String,
    zh: String,
    grammar: String,
    sceneZh: String,
    cefr: Int,
    keywords: List<Pair<String, String>>,
    variants: List<String>,
    showZh: Boolean,
    isFavorite: Boolean,
    isSpeaking: Boolean,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSpeaking) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(grammar)
                Spacer(Modifier.width(6.dp))
                Pill(sceneZh)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSpeak) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "朗读",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "收藏",
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                en,
                style = EnglishSentence,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (showZh) {
                Spacer(Modifier.height(6.dp))
                Text(
                    zh,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (keywords.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "生词",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Column {
                    keywords.forEach { (kEn, kZh) ->
                        Row {
                            Text(
                                kEn,
                                style = EnglishCompact,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(132.dp),
                            )
                            Text(
                                kZh,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (variants.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "换一种说法",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                variants.forEach { v ->
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(width = 3.dp, height = 14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(v, style = EnglishCompact, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Pill(cefrLabel(cefr))
        }
    }
}

/** 章节标题，用于对话页的分组。 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

/** 空状态占位。 */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}