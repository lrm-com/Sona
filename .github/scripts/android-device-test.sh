#!/usr/bin/env bash
set -euo pipefail

mkdir -p .artifacts/device-tests
adb shell input keyevent 82
adb logcat -c
adb shell getprop > .artifacts/device-tests/device-properties.txt

# Do not mask the test exit code while collecting diagnostics/screenshots on failure.
set +e
bash gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2 \
  -Pkotlin.compiler.execution.strategy=in-process \
  --stacktrace 2>&1 | tee .artifacts/device-tests/instrumentation.log
result=${PIPESTATUS[0]}
set -e
adb logcat -d -v threadtime > .artifacts/device-tests/logcat.txt || true
adb pull /sdcard/Pictures/Sona-regression .artifacts/device-tests/screenshots || true
exit "$result"
