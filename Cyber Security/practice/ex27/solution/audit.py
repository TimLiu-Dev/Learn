"""Finds dangerous patterns in GitHub Actions workflows:  python3 solution/audit.py workflows/*.yml"""
import re
import sys
from pathlib import Path

USES = re.compile(r"^\s*(?:-\s+)?uses:\s*[\"']?([^\s\"'#]+)")
RUN = re.compile(r"^(\s*(?:-\s+)?)run:\s*(.*)$")
FOREIGN_TEXT = re.compile(r"\$\{\{[^}]*(github\.head_ref|github\.event\.[\w.*\[\]-]*(title|body|name|message|label|ref))\b[^}]*\}\}")
FOREIGN_CODE = re.compile(r"^\s*ref:.*github\.(event\.pull_request\.head|head_ref)")


def audit(text):
    lines = ["" if line.lstrip().startswith("#") else line for line in text.splitlines()]
    found = []
    privileged = any(re.search(r"\bpull_request_target\b", line) for line in lines)
    run_indent = None   # set while we are inside a run step with many lines

    for number, line in enumerate(lines, 1):
        if not line.strip():
            continue
        indent = len(line) - len(line.lstrip())
        if run_indent is not None and indent <= run_indent:
            run_indent = None

        run = RUN.match(line) if run_indent is None else None
        if run and run[2].startswith(("|", ">")):
            run_indent = len(run[1])
        if (run or run_indent is not None) and FOREIGN_TEXT.search(line):
            found.append((number, "injection"))

        uses = USES.match(line) if run_indent is None else None
        if uses and not uses[1].startswith("./") and not re.search(r"@[0-9a-f]{40}$", uses[1]):
            found.append((number, "unpinned"))
        if privileged and FOREIGN_CODE.search(line):
            found.append((number, "foreign-code"))

    top = [(n, line) for n, line in enumerate(lines, 1) if line.startswith("permissions:")]
    if not top:
        found.append((1, "no-permissions"))
    elif "write-all" in top[0][1]:
        found.append((top[0][0], "no-permissions"))
    return sorted(found)


if __name__ == "__main__":
    for file in sys.argv[1:]:
        for number, rule in audit(Path(file).read_text()):
            print(f"{file}:{number}  {rule}")
