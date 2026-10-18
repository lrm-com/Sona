#!/usr/bin/env bash
set -euo pipefail

mkdir -p .artifacts/device-tests
actual_api="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
if [ -n "${DEVICE_API:-}" ] && [ "$actual_api" != "$DEVICE_API" ]; then
  echo "::error title=Wrong Android image::Expected API $DEVICE_API, booted API $actual_api"
  exit 1
fi
echo "::notice title=Android emulator booted::API $actual_api; starting connectedDebugAndroidTest"
adb shell input keyevent 82
adb logcat -c
adb shell getprop > .artifacts/device-tests/device-properties.txt

# Do not mask the test exit code while collecting diagnostics/screenshots on failure.
set +e
timeout --signal=TERM --kill-after=20s 10m bash gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2 \
  -Pkotlin.compiler.execution.strategy=in-process \
  --stacktrace 2>&1 | tee .artifacts/device-tests/instrumentation.log
result=${PIPESTATUS[0]}
set -e
adb logcat -d -v threadtime > .artifacts/device-tests/logcat.txt || true
adb pull /sdcard/Pictures/Sona-regression .artifacts/device-tests/screenshots || true
exit "$result"
