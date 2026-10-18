#!/usr/bin/env bash
set -euo pipefail
mkdir -p .artifacts/device-tests
"$ANDROID_HOME/emulator/emulator" -version > .artifacts/device-tests/emulator-version.txt 2>&1
if output=$("$ANDROID_HOME/emulator/emulator" -accel-check 2>&1); then
  printf '%s\n' "$output" > .artifacts/device-tests/acceleration.txt
  escaped="${output//$'\n'/%0A}"
  echo "::notice title=Emulator acceleration::$escaped"
else
  printf '%s\n' "$output" > .artifacts/device-tests/acceleration.txt
  escaped="${output//$'\n'/%0A}"
  echo "::error title=Emulator acceleration unavailable::$escaped"
  exit 1
fi
free -m > .artifacts/device-tests/host-memory.txt
df -h > .artifacts/device-tests/host-disk.txt
