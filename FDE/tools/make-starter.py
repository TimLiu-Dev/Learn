#!/usr/bin/env python3
"""Make the learner's aegisops/ and practice/ from their solutions by removing everything between the marks
">>> your part" and "<<< end".

  python3 tools/make-starter.py            refuses to overwrite a folder that exists
  python3 tools/make-starter.py --force    replaces it. This deletes the learner's own work.
"""

import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PAIRS = [("aegisops-solution", "aegisops"), ("practice-solution", "practice")]
SKIP = shutil.ignore_patterns(
    ".venv", "__pycache__", ".*_cache", "node_modules", "dist", ".dev-keys", ".env", "out",
    "0001-*.md", "0002-*.md", "0003-*.md",
)  # fmt: skip
REGION = re.compile(r"^([ \t]*)(\S+) >>> your part: (.*?)\n(.*?)^[^\n]*<<< end[^\n]*\n", re.S | re.M)


def stub(match: re.Match, suffix: str) -> str:
    indent, comment, title, body = match.groups()
    # Lines that start with "..." continue the description of the task.
    more = "".join(line + "\n" for line in re.findall(r"^[ \t]*(?:\S+ )?\.\.\. .*$", body, re.M))
    head = f"{indent}{comment} TODO {title}\n{more}"
    if suffix == ".py":
        return f'{head}{indent}raise NotImplementedError("{title}")\n'
    if suffix == ".ts":
        return f'{head}{indent}throw new Error("TODO {title}");\n'
    return head


def main() -> None:
    for solution, starter in PAIRS:
        source, target = ROOT / solution, ROOT / starter
        if not source.is_dir():
            continue
        if target.exists():
            if "--force" not in sys.argv:
                sys.exit(f"{starter}/ exists. It may contain the learner's work. Use --force to replace it.")
            shutil.rmtree(target)
        shutil.copytree(source, target, ignore=SKIP)
        for path in target.rglob("*"):
            if path.suffix in {".py", ".sql", ".yaml", ".ts", ".md"}:
                text = path.read_text()
                text = re.sub(r"<!-- solution-only -->.*?<!-- /solution-only -->\n+", "", text, flags=re.S)
                path.write_text(REGION.sub(lambda m: stub(m, path.suffix), text))
        print(f"{starter}/ written")


if __name__ == "__main__":
    main()
