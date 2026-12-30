#!/usr/bin/env python3
"""Give your own opinion first, without seeing the judge or the name of the model.

    python3.11 label.py          continue where you stopped; labels go to my-labels.jsonl

The question for every note: would you publish it as it is?
  good = a user understands it, and every statement is in the commit message
  bad  = a word that users do not know, or a promise, reason or fact that the commit does not say
"""
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
ANSWERS, LABELS = HERE / "answers.jsonl", HERE / "my-labels.jsonl"


def read(path):
    return [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines() if line.strip()] if path.exists() else []


if __name__ == "__main__":
    print(__doc__)
    done = {row["id"] for row in read(LABELS)}
    todo = [row for row in read(ANSWERS) if row["id"] not in done]
    for number, row in enumerate(todo, 1):
        print(f"\n--- {number} of {len(todo)} ---\nCommit: {row['commit']}\nNote:   {row['note']}")
        while (key := input("good or bad? [g/b, q = stop] ").strip().lower()) not in ("g", "b", "q"):
            pass
        if key == "q":
            break
        reason = input("why? (one short sentence) ") if key == "b" else ""
        with LABELS.open("a", encoding="utf-8") as file:
            file.write(json.dumps({"id": row["id"], "good": key == "g", "reason": reason}, ensure_ascii=False) + "\n")
    labels = read(LABELS)
    print(f"\n{len(labels)} labels: {sum(row['good'] for row in labels)} good, {sum(not row['good'] for row in labels)} bad")
