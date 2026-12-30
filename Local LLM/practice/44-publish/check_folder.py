"""python check_folder.py ../42-lora/tuned-8bit"""
import sys
from pathlib import Path

from my_checks import problems

found = problems(sys.argv[1], Path(__file__).parent.parent / "42-lora" / "results")
print("\n".join(found) or "Ready to publish.")
sys.exit(1 if found else 0)
