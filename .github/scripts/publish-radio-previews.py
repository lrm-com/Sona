"""Expose only fixed synthetic Compose previews via the Checks API.

Full PNGs remain normal artifacts. Small JPEGs fit GitHub's per-message and per-step
notice limits; no account/device screenshot or other file is eligible.
"""
import base64
import sys
from pathlib import Path

name = sys.argv[1] if len(sys.argv) > 1 else ""
if name not in ("radio-phone", "radio-wide"):
    raise SystemExit("Expected one named synthetic layout preview")
path = Path(".artifacts/radio-previews") / f"{name}.jpg"
if path.is_file():
    data = path.read_bytes()
    if len(data) > 25_000:
        raise SystemExit("Preview exceeds the bounded inspection budget")
    encoded = base64.b64encode(data).decode("ascii")
    chunks = [encoded[i:i + 3800] for i in range(0, len(encoded), 3800)]
    for index, chunk in enumerate(chunks, 1):
        print(f"::notice title=Radio preview {name} {index}/{len(chunks)}::{chunk}")
