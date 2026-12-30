#!/usr/bin/env python3
"""One possible final prompt for the judge.     cd solution && python3.11 judge_prompt.py --model NAME --split dev

It uses the definition from label.py in full sentences. The two examples are new: they are not in answers.jsonl.
"""
import sys
from pathlib import Path

sys.path.append(str(Path(__file__).resolve().parents[1]))
import judge

PROMPT = """You check release notes for the users of a shopping app. Users are not programmers.

A note is BAD if at least one of these is true:
- It says something that the commit does not say: a new fact, number, reason, example, guarantee or plan for the future.
- It contains a technical word that normal users do not know.
Otherwise it is GOOD. Friendly words, a title or another order are fine. A simple explanation of what the commit means for the user is fine too.

Example 1
Commit: Sort favourites by date
Note: Your favourites now show the newest items first, and folders will follow soon.
Verdict: bad. The commit does not announce folders.

Example 2
Commit: Fix NPE in ProfileViewModel when the name is empty
Note: We fixed a crash that happened when your profile had no name.
Verdict: good. It says the same in simple words.

Compare every statement of the note with the commit. Write one short reason, then the verdict.

Commit: {commit}
Note: {note}"""

if __name__ == "__main__":
    judge.main(PROMPT)
