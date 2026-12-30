import re
import subprocess
import sys
from pathlib import Path

work = Path(sys.argv[1])
run = subprocess.run([sys.executable, "-B", "main.py"], cwd=work, capture_output=True, text=True, timeout=20)
assert run.stdout.strip() == "2 anna 55", f"main.py printed {run.stdout.strip()!r} {run.stderr[-200:]}"
code = "\n".join(p.read_text() for p in work.glob("*.py"))
assert not re.search(r"\bget_data\b", code), "the old name is still in the code"
assert "def load_orders(" in code, "load_orders is missing"
assert "def get_data_size(" in code, "get_data_size was renamed too"
