package com.eama.english.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 开源声明。
 *
 * 这里列的每一项都必须是**真实打包进 APK 的依赖**。
 * 写「感谢」之前先核对 `app/build.gradle.kts`；把没用到的库列进致谢，
 * 是虚假署名，比漏写更糟。
 */
@Composable
fun OpenSourceStatement() {
    Column(Modifier.padding(16.dp)) {
        Text("Eama 开源声明", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Eama 本身是自由开源软件，协议为 GNU General Public License v3.0。" +
                "它使用了以下开源组件，感谢上游维护者。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "• AndroidX Core / Lifecycle / Activity（Apache 2.0）\n" +
                "• Jetpack Compose 与 Material 3（Apache 2.0）\n" +
                "• Kotlin 标准库 与 Kotlinx Coroutines（Apache 2.0）\n" +
                "• sherpa-onnx，Android 绑定（Apache 2.0）\n" +
                "• ONNX Runtime，模型推理运行时（MIT）\n" +
                "• Kitten-Nano 英文语音模型（Apache 2.0）\n" +
                "• espeak-ng-data，英文发音词典（GPL v3）",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "关于朗读：本应用内置一个离线语音引擎，模型与词典都打包在安装包里，" +
                "不需要下载任何东西，也不使用系统语音包。" +
                "你也可以在下方切换成系统 TTS 引擎。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "sherpa-onnx 项目主页：\n" +
                "https://github.com/k2-fsa/sherpa-onnx",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "完整许可证文本见仓库 LICENSES/ 目录与 THIRD_PARTY_NOTICES.md。",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
