"""Finds dangerous patterns in GitHub Actions workflows:  python3 starter/audit.py workflows/*.yml"""
import re
import sys
from pathlib import Path


def audit(text):
    """Returns a list of (line number, rule), sorted. The first line is 1. Lines that are only a comment do not count.

    "unpinned"       uses: with something else than 40 hex characters after the @. Local actions (./...) are fine
    "injection"      text that strangers choose, inside of a run step: ${{ github.event.X }} with title, body, name, message,
                     label or ref in X, or ${{ github.head_ref }}. A run step can have many lines (run: |)
    "foreign-code"   the file has the trigger pull_request_target, and a step checks out github.event.pull_request.head
                     Report the line with the ref
    "no-permissions" there is no permissions: at the top level, or it is write-all. Report line 1, or the line with write-all
    """
    found = []
    for number, line in enumerate(text.splitlines(), 1):
        if "uses:" in line and "@v" in line:
            found.append((number, "unpinned"))
    return found


if __name__ == "__main__":
    for file in sys.argv[1:]:
        for number, rule in audit(Path(file).read_text()):
            print(f"{file}:{number}  {rule}")
