#!/usr/bin/env bash
set -euo pipefail
mkdir -p .artifacts/device-tests
# Use the headless binary for probes too; the GUI binary requires extra Qt libraries.
if ! "$ANDROID_HOME/emulator/emulator" -no-window -version > .artifacts/device-tests/emulator-version.txt 2>&1; then
  echo "::warning title=Emulator version probe::Version query failed; see emulator-version.txt. The acceleration and boot checks remain required."
fi
if output=$("$ANDROID_HOME/emulator/emulator" -no-window -accel-check 2>&1); then
  printf '%s\n' "$output" > .artifacts/device-tests/acceleration.txt
  escaped="${output//%/%25}"
  escaped="${escaped//$'\n'/%0A}"
  echo "::notice title=Emulator acceleration::$escaped"
else
  printf '%s\n' "$output" > .artifacts/device-tests/acceleration.txt
  escaped="${output//%/%25}"
  escaped="${escaped//$'\n'/%0A}"
  echo "::error title=Emulator acceleration unavailable::$escaped"
  exit 1
fi
free -m > .artifacts/device-tests/host-memory.txt
df -h > .artifacts/device-tests/host-disk.txt
# Keep the effective AVD settings alongside startup diagnostics.
cp "$ANDROID_AVD_HOME/test.avd/config.ini" .artifacts/device-tests/avd-config.ini
