"""Checks the character limits of the fields in docs/play/listing.md.

Usage, from the repository root:  python3 -I docs/play/check_listing.py
"""

import re
import sys
from pathlib import Path

LIMITS = {
    "App name": 30,
    "Short description": 80,
    "Full description": 4000,
    "Release notes (0.8.0)": 500,
}

text = Path(__file__).with_name("listing.md").read_text(encoding="utf-8")
sections = re.split(r"^## ", text, flags=re.MULTILINE)[1:]
failed = False
for section in sections:
    title = section.splitlines()[0]
    limit = next((v for k, v in LIMITS.items() if title.startswith(k.split(" (")[0])), None)
    if limit is None:
        continue
    block = re.search(r"```\n(.*?)\n```", section, flags=re.DOTALL).group(1)
    count = len(block)
    status = "ok" if count <= limit else "TOO LONG"
    failed |= count > limit
    print(f"{title}: {count} / {limit} {status}")
sys.exit(1 if failed else 0)
