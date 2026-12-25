#!/usr/bin/env python3
"""Make the learner's folders from the solutions, without the parts between ">>> your part" and "<<< end".

  python3 tools/make-starter.py                       makes the folders that do not exist yet
  python3 tools/make-starter.py --force practice      replaces one folder. THIS DELETES THE LEARNER'S WORK.
"""

import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FOLDERS = {f: ROOT / f for f in ("practice", "projects/docs-assistant", "projects/micro-coder", "projects/aegis-coder")}
SKIP = shutil.ignore_patterns("__pycache__", ".pytest_cache", ".env", ".data", "runs", "traces", "adapter", ".venv-training")
REGION = re.compile(r"^([ \t]*)# >>> your part: (.*?)\n(.*?)^[ \t]*# <<< end\n", re.S | re.M)


def stub(match: re.Match, python: bool) -> str:
    indent, title, body = match.groups()
    notes = "".join(f"{line}\n" for line in body.splitlines() if line.strip().startswith("# ..."))
    code = f'{indent}raise NotImplementedError("{title}")\n' if python else ""
    return f"{indent}# TODO: {title}\n{notes}{code}"


def main() -> None:
    force = sys.argv[2:] if sys.argv[1:2] == ["--force"] else []
    if unknown := set(force) - set(FOLDERS):
        sys.exit(f"Unknown: {', '.join(unknown)}. Choose from: {', '.join(FOLDERS)}")
    for name, target in FOLDERS.items():
        if target.exists():
            if name not in force:
                print(f"{name}: exists, not changed")
                continue
            shutil.rmtree(target)
        shutil.copytree(f"{target}-solution", target, ignore=SKIP)
        for path in [*target.rglob("*.py"), *target.rglob("Dockerfile")]:
            path.write_text(REGION.sub(lambda m: stub(m, path.suffix == ".py"), path.read_text()))
        print(f"{name}: written")


if __name__ == "__main__":
    main()
