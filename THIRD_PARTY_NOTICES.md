# Third-Party Notices

Eama is distributed under the GNU General Public License v3.0 (see `LICENSE`).

This project bundles or depends on the following third-party components and
data. Their licenses are reproduced in the `LICENSES/` directory.

## Runtime dependencies

| Component | Version | License | Source |
| --- | --- | --- | --- |
| sherpa-onnx (Android) | v1.13.5 | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime | bundled with sherpa-onnx | MIT | https://github.com/microsoft/onnxruntime |
| AndroidX Core / Lifecycle / Activity | see `gradle/libs.versions.toml` | Apache-2.0 | https://developer.android.com/jetpack |
| Jetpack Compose / Material 3 | see `gradle/libs.versions.toml` | Apache-2.0 | https://developer.android.com/compose |
| Kotlin standard library / kotlinx.coroutines | see `gradle/libs.versions.toml` | Apache-2.0 | https://kotlinlang.org |

## Model assets

| Asset | License | Source | Distribution |
| --- | --- | --- | --- |
| Kitten-Nano English voice model v0.1 (fp16) | Apache-2.0 | https://github.com/KittenML/KittenTTS · [sherpa-onnx package](https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kitten-nano-en-v0_1-fp16.tar.bz2) | Weights (`model.fp16.onnx`) are **not** bundled; download separately |
| espeak-ng-data pronunciation dictionaries | GPL-3.0 | https://github.com/espeak-ng/espeak-ng | Bundled |

The Kitten-Nano model directory retains its upstream `LICENSE` and `README.md`
under `app/src/main/assets/kitten-nano-en-v0_1-fp16/`. The ~23 MiB
`model.fp16.onnx` weight file is deliberately excluded from the repository to
avoid a large binary in git history; `tokens.txt` and `voices.bin` remain.

## Notes

- No payment QR code, payment URI, or QR image is part of the public source
  release. The support screen only states that the app is free.
- `LICENSES/GPL-3.0.txt` is the license for Eama itself and for espeak-ng-data.
- `LICENSES/Apache-2.0.txt` covers sherpa-onnx, AndroidX, Compose, Kotlin, and
  the Kitten-Nano model.
- `LICENSES/MIT.txt` covers ONNX Runtime.

If you redistribute a built APK, keep this notice and the `LICENSES/` directory
with the distribution, as required by the upstream licenses.
