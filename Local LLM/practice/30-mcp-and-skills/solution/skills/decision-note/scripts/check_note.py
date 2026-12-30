#!/usr/bin/env python3
"""check_note.py FILE: prints OK, or what is wrong with a decision note."""
import re
import sys
from pathlib import Path

file = Path(sys.argv[1])
text = file.read_text()
problems = []
if not re.fullmatch(r"[a-z0-9-]+\.md", file.name):
    problems.append("the file name may contain only small letters, digits and hyphens")
if not re.match(r"# Decision: \S", text):
    problems.append('the first line must start with "# Decision: "')
if not re.search(r"^Date: \d{4}-\d{2}-\d{2}$", text, re.M):
    problems.append('a line "Date: YYYY-MM-DD" is missing')
if not re.search(r"^Status: (proposed|accepted|replaced)$", text, re.M):
    problems.append('a line "Status: proposed" is missing')
for title in ("Problem", "Decision", "Consequences"):
    section = re.search(rf"^## {title}\n(.*?)(?=^## |\Z)", text, re.M | re.S)
    if not section or not section[1].strip():
        problems.append(f'the section "## {title}" is missing or empty')
print("\n".join(f"- {p}" for p in problems) if problems else "OK")
sys.exit(1 if problems else 0)
