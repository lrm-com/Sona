# Third-party notices

Sona itself is licensed under **GPL-3.0-or-later**; see [LICENSE](LICENSE).

This file lists the third-party components distributed with (or compiled into) the
Sona APK, together with their licenses. Every component below is Apache-2.0, which is
one-way compatible with GPL-3.0. No proprietary or GPL-incompatible SDK is bundled.

The same list is shown inside the app under **设置 → 关于 → 开源许可**, together with
the full license texts. The mirror packaged into the APK lives at
`app/src/main/res/raw/third_party_notices.txt`; if you edit one copy, update the other.

## Runtime libraries

| Component | Version | License |
| --- | --- | --- |
| androidx.core:core-ktx | 1.15.0 | Apache-2.0 |
| androidx.security:security-crypto | 1.1.0 | Apache-2.0 |
| androidx.activity:activity-compose | 1.9.3 | Apache-2.0 |
| androidx.lifecycle:lifecycle-runtime-compose | 2.8.7 | Apache-2.0 |
| androidx.palette:palette-ktx | 1.0.0 | Apache-2.0 |
| androidx.compose.ui:ui | 1.7.6 | Apache-2.0 |
| androidx.compose.ui:ui-tooling-preview | 1.7.6 | Apache-2.0 |
| androidx.compose.foundation:foundation | 1.7.6 | Apache-2.0 |
| androidx.compose.material3:material3 | 1.4.0-alpha17 | Apache-2.0 |
| androidx.compose.material:material-icons-extended | 1.7.6 | Apache-2.0 |
| androidx.media3:media3-exoplayer | 1.5.1 | Apache-2.0 |
| androidx.media3:media3-session | 1.5.1 | Apache-2.0 |
| androidx.media3:media3-common | 1.5.1 | Apache-2.0 |
| androidx.media3:media3-ui | 1.5.1 | Apache-2.0 |
| com.squareup.okhttp3:okhttp | 4.12.0 | Apache-2.0 |
| com.google.zxing:core | 3.5.3 | Apache-2.0 |
| io.coil-kt:coil-compose | 2.7.0 | Apache-2.0 |
| org.jetbrains.kotlinx:kotlinx-coroutines-android | 1.8.1 | Apache-2.0 |

Kotlin and the Kotlin standard library are distributed under Apache-2.0.

## Bundled source code

| Component | Pin | License |
| --- | --- | --- |
| material-color-utilities (Java subset: CAM16 / HCT / TonalPalette) | `dd62982dfdefdfc9232ce8d76e122fb1c6d188ae` | Apache-2.0 |

The seven files under `app/src/main/java/com/sona/music/color/` are a lightly repackaged
copy of Google's CAM16/HCT solver; only package and import names were changed. The
upstream license and copyright headers are preserved, and a verbatim copy of the
upstream license is vendored at `third_party/material-color-utilities/LICENSE`.

## Build- and test-only libraries

Not distributed in the release APK: Android Gradle Plugin, Kotlin compiler, JUnit 4,
Robolectric, androidx.test, Espresso and Compose UI test artifacts (Apache-2.0, EPL-1.0
and BSD-style licenses respectively as published by their projects).

## References (no code copied)

Sona's native KuGou API implementation was written against the publicly documented
request contracts of these projects. They are referenced for API behaviour only; no
source code from them is included, and they are not bundled in the APK.

- **EchoMusic** (`hoowhoami/EchoMusic`) — GPL-3.0. KuGou route contract and pinned
  KuGouMusicApi submodule revision.
- **KuGouMusicApi** (`MakcRe/KuGouMusicApi`, pin `283f1e97b110726b208a64b486a657c0fc0a6126`)
  — MIT. Server-side route names, parameters and response shapes.

Because these are only consulted as protocol documentation and not compiled into Sona,
their licenses do not extend to this repository; Sona's GPL-3.0-or-later choice is
nevertheless compatible with both.

## Music, artwork and trademarks

KuGou trademarks, audio streams, cover art, lyrics and other service content belong to
their respective owners. This project grants no rights to them. See the in-app
用户协议 and 隐私政策 for the user-facing statement.

## Apache-2.0 notice

```
Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

The full Apache-2.0 text shipped inside the APK is the `META-INF/AL2.0` entry that
Gradle merges from the dependency archives (see the `packaging` block in
`app/build.gradle.kts`).
