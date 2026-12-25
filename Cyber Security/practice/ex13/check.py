"""Compares your review with the answers:  python3 check.py            (or: python3 check.py solution/review.md)

It tells you how many problems you have found per file, but not which ones are missing.
"""
import json
import re
import sys
from pathlib import Path

here = Path(__file__).parent
answers = json.loads((here / "solution/answers.json").read_text())
text = Path(sys.argv[1]).read_text() if len(sys.argv) > 1 else (here / "starter/review.md").read_text()

rows = []
for line in text.splitlines():
    cells = [c.strip().strip("`") for c in line.strip().strip("|").split("|")]
    if len(cells) == 6 and re.fullmatch(r"\d+", cells[1]) and cells[0] != "Example.kt":
        rows.append((cells[0].split("/")[-1], int(cells[1]), [int(n) for n in re.findall(r"\d+", cells[2])], cells))
if not rows:
    sys.exit("No findings yet. Fill in the table in starter/review.md. The column Line must contain one number.")

found, alarms = set(), []
for file, line, cwes, cells in rows:
    near = [p for p in answers["problems"] if p["file"] == file and p["lines"][0] - 2 <= line <= p["lines"][1] + 2]
    match = [p for p in near if set(cwes) & set(p["cwe"])]
    trap = next((t for t in answers["traps"] if t["file"] == file and t["lines"][0] <= line <= t["lines"][1]), None)
    if match:
        found.add(match[0]["id"] if match[0]["id"] not in found or len(match) == 1 else match[1]["id"])
        if len(cells[3].split()) < 4 or len(cells[4].split()) < 2:
            print(f"NOTE   {file}:{line}  Found. Now describe the attack and the fix so that the author can act on it.")
    elif near and not trap:
        alarms.append(f"CLOSE  {file}:{line}  Something is wrong here, but it is not CWE {cwes}.")
    elif trap:
        alarms.append(f"ALARM  {file}:{line}  {trap['why']}")
    else:
        alarms.append(f"ALARM  {file}:{line}  Nothing is known at this place. Can you describe an attack step by step?")

print("\n".join(alarms))
total = len(answers["problems"])
for file in sorted({p["file"] for p in answers["problems"]}):
    all_ids = {p["id"] for p in answers["problems"] if p["file"] == file}
    print(f"{file:24} {len(all_ids & found)} of {len(all_ids)}")
false = sum(a.startswith("ALARM") for a in alarms)
print(f"\nFound {len(found)} of {total}, false alarms: {false}")
print("Very good. Compare your words with solution/review.md." if len(found) >= 9 and false <= 1
      else "A good first review finds 6. Read the removed lines, and compare similar functions with each other.")
sys.exit(0 if len(found) >= 9 and false <= 1 else 1)
