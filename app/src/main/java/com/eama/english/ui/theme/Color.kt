package com.eama.english.ui.theme

import androidx.compose.ui.graphics.Color

// 主色：沉稳的靛蓝，暗示「语言/学习」
val Indigo40 = Color(0xFF3F51B5)
val Indigo80 = Color(0xFFB0BCF5)
val IndigoDark = Color(0xFF2C3A8C)

// 辅色：暖橙，作为强调与收藏色
val Amber40 = Color(0xFFE8871A)
val Amber80 = Color(0xFFFFD9A0)

/**
 * 暗色模式专用的琥珀容器色。
 *
 * 暗色下不能沿用 Amber40 当容器色：它是高饱和亮橙，配上 Amber80 的文字
 * 只有 1.98:1 对比度，远低于 4.5:1 下限——实际效果是「有一行字，
 * 但看不清写了什么」。受影响的不止本页，例句朗读高亮卡片也是这个底色。
 *
 * M3 的做法是容器在暗色下降彩度：底变暗、前景变亮。
 * 改完正文有 8.28:1，页脚小字即使降到 75% 不透明度也还有 5.43:1。
 */
val AmberDark = Color(0xFF5A3600)
val AmberOnDark = Color(0xFFFFDDB3)

// 三级色：青绿，用于「已掌握/正确」等正向反馈
val Teal40 = Color(0xFF00897B)
val Teal80 = Color(0xFF9FD9D1)

val Red40 = Color(0xFFB3261E)
val Red80 = Color(0xFFF2B8B5)

// 中性色
val Neutral99 = Color(0xFFFBFBFF)
val Neutral95 = Color(0xFFF2F2F9)
val Neutral90 = Color(0xFFE3E1EC)
val Neutral30 = Color(0xFF47464F)
val Neutral20 = Color(0xFF322F3A)
val Neutral10 = Color(0xFF1C1B20)