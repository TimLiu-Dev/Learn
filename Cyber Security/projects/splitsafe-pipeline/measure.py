"""How good are your rules?   python3 measure.py starter known        python3 measure.py starter unseen"""
import json
import re
import subprocess
import sys
from pathlib import Path

here = Path(__file__).parent
version, folder = sys.argv[1], here / "rule-tests" / sys.argv[2]
try:
    done = subprocess.run(["semgrep", "scan", "--metrics=off", "--quiet", "--no-git-ignore", "--json", "--config", str(here / version / "rules.yml"), str(folder)], capture_output=True, text=True)
except FileNotFoundError:
    sys.exit("Semgrep is not installed. See README.md")
result = json.loads(done.stdout)
if result["errors"]:
    sys.exit("The rules have an error: " + str(result["errors"][0].get("message", result["errors"][0])))
alarms = {(r["check_id"].split(".")[-1], Path(r["path"]).name, r["start"]["line"]) for r in result["results"]}
bugs = {(m[1], file.name, n) for file in folder.glob("*.kt") for n, line in enumerate(file.read_text().splitlines(), 1) if (m := re.search(r"// BUG ([\w-]+)", line))}
for found in sorted(alarms | bugs):
    print("found      " if found in alarms & bugs else "FALSE ALARM" if found in alarms else "MISSED     ", *found)
hits = len(alarms & bugs)
print(f"\nPrecision {hits}/{len(alarms)}, recall {hits}/{len(bugs)}")
