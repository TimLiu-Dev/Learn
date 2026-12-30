"""Write your cases here. Python allows line breaks between three quotes, a line of JSON does not.

    python3.11 make_cases.py > cases.jsonl
"""
import hashlib
import json

CASES = [
    {   # An example. Replace it with your own cases.
        "id": "extract-manifest-1",
        "category": "extract",
        "prompt": """Which permission does this Android manifest ask for? Reply with only the full name.

<manifest>
    <uses-permission android:name="android.permission.CAMERA" />
</manifest>""",
        "checks": [{"type": "exact", "value": "android.permission.CAMERA"}],
        "good_answer": "android.permission.CAMERA",
    },
    # Add "group": "extract-manifest-1" to every case that uses the same text.
]


def split_of(group, holdout_share=0.25):
    """From Lab 2: the name of the group decides, not the position in the file."""
    position = int(hashlib.sha256(group.encode()).hexdigest()[:8], 16) / 16**8
    return "holdout" if position < holdout_share else "dev"


for case in CASES:
    case.setdefault("group", case["id"])
    case["split"] = split_of(case["group"])
    print(json.dumps(case, ensure_ascii=False))
