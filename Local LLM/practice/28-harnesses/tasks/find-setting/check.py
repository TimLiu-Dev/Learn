import sys
from pathlib import Path

answer = Path(sys.argv[1]) / "answer.txt"
assert answer.exists(), "answer.txt is missing"
assert answer.read_text().strip() == "90", f"answer.txt contains {answer.read_text().strip()[:60]!r}, expected '90'"
