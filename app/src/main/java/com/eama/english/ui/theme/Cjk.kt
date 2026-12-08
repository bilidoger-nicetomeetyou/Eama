package com.eama.english.ui.theme

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * 「支持 Eama」这一页专用的中文排版尺度。
 *
 * ## 为什么不用全局 Typography
 *
 * 全局那套字号是按拉丁字母的行距经验配的（正文 1.3~1.6 倍）。
 * 中文方块字没有 ascender／descender，字面高度撑满行框，
 * 同样的倍数排出来会挤成一坨。所以这里单独定一套：
 *
 * - 行距随字号变小而**倍数变大**（大字 1.31 → 小字 1.71）。
 *   小字本身容错低，更需要行距把它托开；大字字面已经够重，
 *   行距再大反而散。
 * - 字重只用 SemiBold 及以上。中文正文用 Bold 会糊成一团黑块，
 *   这是宋体时代的经验，落到无衬线屏幕上更明显。
 * - [micro] 给页脚这类可有可无的小字，正对比度要求可以放宽，
 *   但字号不再往下掉，11sp 是中文在 420dpi 上还能认读的下限。
 *
 * ## 拉丁片段单独处理
 *
 * 页面上出现的中文里夹着 "Eama"、"10" 这类拉丁片段。它们跟着中文字体排
 * 会显得又矮又窄，和周围不在一个调上；[serifRun] 把它们换成衬线体
 * 并收紧字距——衬线体本来就是给拉丁字母设计的，混排里反而是加分项，
 * 顺带把「这是个学英语的 App」这件事说了一遍。
 */
object Cjk {

    /** 主标题。行距 1.31，大字要压紧才有力。 */
    val display = TextStyle(
        fontSize = 26.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        color = androidx.compose.ui.graphics.Color.Unspecified,
    )

    /** 标题下的引导句，1.73 倍行距让长句读起来不赶。 */
    val lead = TextStyle(fontSize = 15.sp, lineHeight = 26.sp)

    /** 小节标题。 */
    val title = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)

    /** 正文。 */
    val body = TextStyle(fontSize = 14.sp, lineHeight = 24.sp)

    /** 卡片里的说明文字，比正文再小半号。 */
    val caption = TextStyle(fontSize = 13.sp, lineHeight = 21.sp)

    /** 页脚。 */
    val micro = TextStyle(fontSize = 11.sp, lineHeight = 17.sp, letterSpacing = 0.2.sp)

    /**
     * 提示性小字。
     *
     * 比 [caption] 再小半号，并加 0.2sp 字距：字越小越要靠字距把单个字撑开，
     * 否则 12sp 以下的中文会挤成灰灰的一条，读起来费力。
     */
    val hint = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.2.sp)
}

/**
 * 把 [text] 里的 [latin] 一段换成衬线体，并收紧字距。
 *
 * 收紧的是**字距**不是字宽：衬线体在小字号下默认字距偏松，
 * 混排时会显得比旁边的中文「胖」一圈，收一点才对齐。
 */
fun serifRun(text: String, latin: String): AnnotatedString = buildAnnotatedString {
    val at = text.indexOf(latin)
    if (latin.isEmpty() || at < 0) {
        append(text)
        return@buildAnnotatedString
    }
    append(text.substring(0, at))
    withStyle(
        SpanStyle(
            fontFamily = EnglishFamily,
            letterSpacing = (-0.3).sp,
        ),
    ) { append(latin) }
    append(text.substring(at + latin.length))
}
