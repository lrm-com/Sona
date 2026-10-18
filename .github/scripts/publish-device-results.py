"""Publish instrumentation failures/counts even when the log/artifact CDN is inaccessible."""
import os
import pathlib
import sys
import xml.etree.ElementTree as ET


def annotation(level, title, message):
    escaped = message[:20000].replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    print(f"::{level} title={title}::{escaped}")


count = failures = skipped = 0
for path in pathlib.Path("app/build/outputs/androidTest-results/connected").rglob("TEST-*.xml"):
    suite = ET.parse(path).getroot()
    count += int(suite.get("tests", 0))
    failures += int(suite.get("failures", 0)) + int(suite.get("errors", 0))
    skipped += int(suite.get("skipped", 0))
    for case in suite.iter("testcase"):
        for failure in list(case.findall("failure")) + list(case.findall("error")):
            annotation("error", case.get("classname", "") + "." + case.get("name", ""),
                       failure.text or failure.get("message", ""))

for name in ("assemble.log", "instrumentation.log"):
    path = pathlib.Path(".artifacts/device-tests") / name
    if path.exists():
        text = path.read_text(errors="replace")
        if "BUILD SUCCESSFUL" not in text:
            errors = [line for line in text.splitlines() if line.startswith(("e: ", "error: ")) or " FAILED" in line]
            annotation("error", name, "\n".join(errors) or "\n".join(text.splitlines()[-60:]))

# The emulator action's boot log is otherwise only available on the separate log CDN.
if not count:
    for filename in ("emulator-version.txt", "acceleration.txt", "disk-budget.txt", "avd-config.ini"):
        probe = pathlib.Path(".artifacts/device-tests") / filename
        if probe.exists():
            annotation("notice", filename, probe.read_text(errors="replace")[-4000:])
    path = pathlib.Path(".artifacts/device-tests/emulator.log")
    if path.exists():
        lines = path.read_text(errors="replace").splitlines()
        important = [line for line in lines if any(word in line.lower() for word in ("error", "fatal", "panic", "kvm", "vulkan", "accel", "emulator version"))]
        annotation("error", "Emulator startup diagnostics", "\n".join(important[:45] + lines[-30:]))

message = f"Android emulator API {os.environ.get('DEVICE_API', '?')}: tests={count}, failures/errors={failures}, skipped={skipped}. "
message += "These are connected Android instrumentation tests, not Robolectric or physical-phone tests."
annotation("notice" if count and not failures and not skipped else "error", "Android device verification", message)
if not count or failures or skipped:
    sys.exit(1)
