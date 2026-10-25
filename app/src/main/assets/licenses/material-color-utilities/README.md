# Material Color Utilities (Java subset)

Source: https://github.com/material-foundation/material-color-utilities
Pinned commit: `dd62982dfdefdfc9232ce8d76e122fb1c6d188ae`
License: Apache-2.0; see LICENSE and the copyright headers in each source file.

The seven files under `app/src/main/java/com/sona/music/color/` implement Google's
actual CAM16/HCT solver and tonal palettes. Only package/import names have been
prefixed with `com.sona.music.color` to avoid namespace collisions. No algorithm
changes. Vendoring this small, pure-Java subset avoids bringing in a View UI
library solely for color conversion, and makes the solver testable on the JVM.

Sona's palette-role selection is separate Kotlin code in `ui/theme/SonaTheme.kt`.
There is no HSL/HSV approximation of HCT in Sona's palette generation.
