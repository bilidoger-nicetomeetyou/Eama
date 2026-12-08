package com.eama.english

/**
 * 跨层共享的取值范围与标识。
 *
 * 单独放一个文件，是因为这些值同时被 data（读写 prefs）、speech（应用语速）
 * 和 ui（滑块范围）用到。放在任何一层都会让另一层反向依赖，
 * 而范围一旦在两处各写一遍，就会出现「界面显示 1.15、实际按 1.0 发音」
 * 这种同一个数字有两个答案的问题。
 */

/** 语速下限。1.0 为原速。 */
const val MIN_RATE = 0.5f

/** 语速上限。 */
const val MAX_RATE = 1.5f

/**
 * 内置离线 TTS 引擎的标识。
 *
 * 它只是本应用内部的一个标记，不是真实包名，所以不会和系统里任何已安装的
 * TTS 引擎重名。存进 prefs 时用它，存 null 表示「系统默认」。
 */
const val BUILTIN_ENGINE = "builtin_sherpa"
