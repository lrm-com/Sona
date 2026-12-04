"""Publish instrumentation failures/counts even when the log/artifact CDN is inaccessible."""
import os
import pathlib
import sys
import xml.etree.ElementTree as ET


def annotation(level, title, message):
    escaped = message[:20000].replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    print(f"::{level} title={title}::{escaped}")


def failure_candidates(text):
    """Gradle `FAILED` markers, Kotlin compiler errors, and lowercase failed/crashed
    instrumentation lines (e.g. ``Process crashed.``, ``Tests on ... failed:``)."""
    hits = []
    for line in text.splitlines():
        low = line.lower()
        if line.startswith(("e: ", "error: ")) or " FAILED" in line \
                or "failed" in low or "crash" in low:
            hits.append(line)
    return hits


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
            errors = failure_candidates(text)
            annotation("error", name, "\n".join(errors[-120:]) or "\n".join(text.splitlines()[-60:]))
            if name == "instrumentation.log" and not count:
                # A booted emulator can fail before any testcase (installation/runner/UTP).
                # A bare "connectedDebugAndroidTest FAILED" is not actionable when the
                # separate log CDN is inaccessible. This only publishes existing output.
                lines = text.splitlines()
                start = next((i for i, line in enumerate(lines) if "What went wrong:" in line), None)
                context = lines[start:start + 28] if start is not None else lines[-60:]
                context += [line for line in lines if any(marker in line for marker in
                    ("Caused by:", "INSTALL_FAILED", "Test run failed", "DeviceException", "No tests found"))]
                annotation("error", "Instrumentation startup failure", "\n".join(context))
        elif name == "instrumentation.log" and not count:
            # Suite-level fallback: the build reported success but no TEST-*.xml survived
            # (API36 previously published nothing actionable in this state). Surface any
            # failed/crashed markers so the check names at least one concrete line.
            errors = failure_candidates(text)
            if errors:
                annotation("error", "Instrumentation suite failure (no test XML)",
                           "\n".join(errors[-120:]))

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
