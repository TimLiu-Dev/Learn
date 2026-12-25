"""Finds Micro-Coder next to this folder. Project 3 uses your own Project 2.

If your Micro-Coder is not finished, set MICRO_CODER=../micro-coder-solution
"""

import os
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
MICRO_CODER = Path(os.environ.get("MICRO_CODER") or HERE.parent / HERE.name.replace("aegis", "micro")).resolve()
if not (MICRO_CODER / "microcoder").is_dir():
    sys.exit(f"There is no Micro-Coder in {MICRO_CODER}")
sys.path.insert(0, str(MICRO_CODER))
