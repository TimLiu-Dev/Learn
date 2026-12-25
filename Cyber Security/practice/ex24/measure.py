"""How good is a rule? Compares the result of Semgrep with the comments "// BUG" in the code.

  python3 measure.py starter code        python3 measure.py starter unseen
"""
import json
import subprocess
import sys
from pathlib import Path

here = Path(__file__).parent
version, folder = sys.argv[1], here / sys.argv[2]
command = ["semgrep", "scan", "--metrics=off", "--quiet", "--json", "--config", str(here / version / "rules.yml"), str(folder)]
try:
    done = subprocess.run(command, capture_output=True, text=True)
except FileNotFoundError:
    sys.exit("Semgrep is not installed. See README.md")
result = json.loads(done.stdout)
if result["errors"]:
    sys.exit("The rule has an error: " + result["errors"][0].get("message", str(result["errors"][0])))

alarms = {(Path(r["path"]).name, r["start"]["line"]) for r in result["results"]}
bugs = {(file.name, n) for file in folder.glob("*.kt") for n, line in enumerate(file.read_text().splitlines(), 1) if "// BUG" in line}

for file, line in sorted(alarms | bugs):
    kind = "found      " if (file, line) in alarms & bugs else "FALSE ALARM" if (file, line) in alarms else "MISSED     "
    print(f"{kind} {file}:{line}")
hits = len(alarms & bugs)
print(f"\nPrecision: {hits} of {len(alarms)} alarms were real" + (f" ({hits / len(alarms):.0%})" if alarms else ""))
print(f"Recall:    {hits} of {len(bugs)} bugs were found ({hits / len(bugs):.0%})")
