"""Check the project lines of your CV, then write a clean copy without the tags.

    python3.11 check_cv.py              reads cv.md and evidence.json, writes cv-clean.md
"""
import json
import sys
from pathlib import Path

try:
    from claims import problems, split_tags
    split_tags("")
except NotImplementedError:
    sys.exit("Write claims.py first, or copy it from your lab.")

evidence = json.loads(Path("evidence.json").read_text())
clean, bad = [], 0
for line in Path("cv.md").read_text().splitlines():
    if line.startswith("- "):
        for problem in problems(line, evidence):
            bad += 1
            print(f"{problem}\n    {line}")
        line = split_tags(line)[0]
    clean.append(line)
for name, item in evidence.items():
    if not Path(item["file"]).expanduser().exists():
        bad += 1
        print(f"evidence {name}: the file {item['file']} does not exist")
if bad:
    sys.exit(f"\n{bad} problem(s). Nothing was written.")
Path("cv-clean.md").write_text("\n".join(clean) + "\n")
print("Every line has evidence. Written: cv-clean.md")
