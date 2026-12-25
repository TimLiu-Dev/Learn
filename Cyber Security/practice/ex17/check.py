"""Checks your answers in answers.txt:  python3 check.py

The correct answers are stored only as hashes, so this file is no spoiler.
"""
import hashlib
import sys
from pathlib import Path

HASHES = {
    "payment_key": "ecd2f996b0005097",
    "forgotten_screen": "1b333c77609e6b7f",
    "staging_host": "473e0e5e4783ae24",
    "support_login": "50213389d13c3b0a",
    "location_receiver": "02da8d2eafe1be3a",
    "premium_file": "4e8a8c3573e213fd",
}
answers = dict(line.split("=", 1) for line in (Path(__file__).parent / "answers.txt").read_text().splitlines() if "=" in line and not line.startswith("#"))
right = 0
for name, wanted in HASHES.items():
    given = answers.get(name, "").strip().strip('"').rstrip("/").lower()
    ok = hashlib.sha256(f"ex17:{name}:{given}".encode()).hexdigest()[:16] == wanted
    right += ok
    print("PASS" if ok else "FAIL" if given else "    ", name)
print(f"{right} of {len(HASHES)}")
sys.exit(0 if right == len(HASHES) else 1)
