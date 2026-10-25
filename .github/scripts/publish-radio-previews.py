"""Publish small, synthetic Compose captures when artifact-CDN access is unavailable.

Only the two fixed layout-test images are eligible, never account/device screenshots.
The PNGs are also uploaded as normal artifacts. These notices allow read-only inspection
through the Checks API; they are not substitutes for device or live-account verification.
"""
import base64
from pathlib import Path

root = Path('.artifacts/radio-previews')
for name in ('radio-phone', 'radio-wide'):
    path = root / f'{name}.png'
    if not path.is_file():
        continue
    data = path.read_bytes()
    if len(data) > 180_000:
        print(f'::notice title=Radio preview size::{name} saved as an artifact; too large for inline inspection.')
        continue
    encoded = base64.b64encode(data).decode('ascii')
    chunks = [encoded[i:i + 18000] for i in range(0, len(encoded), 18000)]
    for index, chunk in enumerate(chunks, 1):
        print(f'::notice title=Radio preview {name} {index}/{len(chunks)}::{chunk}')
