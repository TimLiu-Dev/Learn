"""Raw results: one JSON object per line. A stopped run continues, because every job has a key."""
import hashlib
import json
from pathlib import Path


def key_of(*parts):
    """The same parts give the same key, today and tomorrow. (Python's own hash() changes with every start.)"""
    return hashlib.sha256(json.dumps(parts, sort_keys=True, ensure_ascii=False).encode()).hexdigest()[:16]


def append(path, row):
    """Add one row. Repairs a last line that was cut by a crash, so that the new row starts on its own line."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("ab+") as file:
        if file.tell() > 0:
            file.seek(-1, 2)
            if file.read(1) != b"\n":
                file.write(b"\n")
        file.write(json.dumps(row, ensure_ascii=False).encode() + b"\n")


def read(path):
    """All complete rows. A line that was cut by a crash is left out."""
    path, rows = Path(path), []
    if path.exists():
        for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
            try:
                rows.append(json.loads(line))
            except ValueError:
                pass
    return rows


def finished(rows):
    """Keys of the jobs that are done. A job with an error is not done, so the next start tries it again."""
    return {row["key"] for row in rows if row.get("key") and "error" not in row}
