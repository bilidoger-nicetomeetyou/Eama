# Eama

Eama 是一个离线英语学习 Android 应用：场景词库、朗读、收藏与对话小测都在本机完成。

## 许可证

本项目整体以 **GNU General Public License v3.0** 发布，完整文本见 [`LICENSE`](LICENSE) 与
[`LICENSES/GPL-3.0.txt`](LICENSES/GPL-3.0.txt)。第三方组件与数据集的许可证见
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。

## 构建

要求：

- JDK 17
- Android SDK（compileSdk 37）
- 可访问 Maven Central / Google Maven / JitPack

`local.properties` 中的 SDK 路径需要由开发者本机生成：

```properties
sdk.dir=/path/to/Android/Sdk
```

构建 debug APK：

```bash
./gradlew :app:assembleDebug
```

## 公开源码版本说明

- 公开源码**不包含**微信收款码、付款链接、二维码图片及相关分享逻辑。原始构建中的
  收款信息属于个人财务数据，只保留在作者的本地构建中。
- 应用功能不依赖收款码；支持页仅保留免费声明与开源说明。
- 语音资产：
  - `espeak-ng-data` 发音词典（GPL-3.0）随仓库提供。
  - Kitten-Nano 英文语音模型（Apache-2.0）**不随仓库分发**。运行或构建完整 APK 前，
    需要下载官方模型并解压到 `app/src/main/assets/kitten-nano-en-v0_1-fp16/`：

    ```bash
    curl -L -o /tmp/kitten-nano-en-v0_1-fp16.tar.bz2 \
      https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kitten-nano-en-v0_1-fp16.tar.bz2
    tar -xf /tmp/kitten-nano-en-v0_1-fp16.tar.bz2 -C app/src/main/assets/
    ```

    仓库保留 `tokens.txt`、`voices.bin`、模型许可证与 `espeak-ng-data`，仅排除约 23 MiB 的
    `model.fp16.onnx`，避免大二进制进入 git 历史。
- 构建产物（`build/`、APK、`local.properties`）不进入仓库。
