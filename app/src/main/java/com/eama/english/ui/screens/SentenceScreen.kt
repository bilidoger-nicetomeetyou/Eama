package com.eama.english.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eama.english.data.SavedItem
import com.eama.english.ui.EamaViewModel

@Composable
fun SentenceScreen(
    vm: EamaViewModel,
    speakingId: String?,
    onSpeak: (String, String) -> Unit,
    onSpeakAll: (List<Pair<String, String>>) -> Unit,
) {
    val showZh = vm.prefs.showZh

    Column(Modifier.fillMaxSize()) {
        // 语法点筛选条：横向滚动，避免在窄屏上挤成两行
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = vm.onlyFavorites,
                onClick = { vm.onlyFavorites = !vm.onlyFavorites },
                label = { Text("只看收藏") },
                leadingIcon = {
                    Icon(Icons.Default.Star, contentDescription = null, Modifier.height(18.dp))
                },
            )
            Spacer(Modifier.width(4.dp))
            vm.grammarOptions.forEach { g ->
                FilterChip(
                    selected = vm.filter.grammar == g,
                    onClick = { vm.setGrammarFilter(g) },
                    label = { Text(g) },
                )
            }
        }

        val list = vm.visibleSentences

        ActionBar(
            onRegenerate = vm::regenerate,
            showZh = showZh,
            onToggleZh = { show -> vm.updatePrefs { it.copy(showZh = show) } },
            onSpeakAll = {
                // 一次性交给 TTS 排队，逐条 speak() 会把前面的句子掐断成杂音
                onSpeakAll(list.map { it.en to it.en })
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        if (list.isEmpty()) {
            EmptyHint(
                if (vm.onlyFavorites) "还没有收藏的例句，点卡片上的书签试试" else "当前筛选下没有例句",
            )
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "${list.size} 条例句 · 场景「${vm.selectedScene?.zh ?: "-"}」",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(list) { s ->
                SentenceCard(
                    en = s.en,
                    zh = s.zh,
                    grammar = s.grammar,
                    sceneZh = s.sceneZh,
                    cefr = s.cefr,
                    keywords = s.keywords.map { it.en to it.zh },
                    variants = s.variants,
                    showZh = showZh,
                    isFavorite = vm.isFavorite(s.en),
                    isSpeaking = speakingId == s.en,
                    onToggleFavorite = {
                        vm.toggleFavorite(
                            SavedItem(
                                id = s.en,
                                en = s.en,
                                zh = s.zh,
                                tag = s.grammar,
                                scene = s.sceneZh,
                                cefr = s.cefr,
                                isDialogue = false,
                                savedAt = System.currentTimeMillis(),
                            )
                        )
                    },
                    onSpeak = { onSpeak(s.en, s.en) },
                )
            }
        }
    }
}