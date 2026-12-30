#!/usr/bin/env python3
"""Check a case file before you trust it.

    python3.11 check_cases.py cases.jsonl [--run-code]

Every case must have the right fields. Its good answer must pass, and an empty or silly answer must fail.
"""
import argparse
import collections
import hashlib
import json
from pathlib import Path

from graders import grade

FIELDS = {"id": str, "category": str, "split": str, "group": str, "prompt": str, "checks": list, "good_answer": str}
SILLY = "I am a language model and I am happy to help you with this request."


def load(path):
    lines = [line for line in Path(path).read_text(encoding="utf-8").splitlines() if line.strip()]
    return [json.loads(line) for line in lines]


def version(cases):
    """A short fingerprint. It changes if a prompt or a check changes, but not if you only change the order."""
    lines = sorted(json.dumps([c["id"], c["prompt"], c["checks"]], sort_keys=True, ensure_ascii=False) for c in cases)
    return hashlib.sha256("\n".join(lines).encode()).hexdigest()[:10]


def problems(cases, run_code=False):
    found, splits = [], collections.defaultdict(set)
    ids = collections.Counter(case.get("id") for case in cases)
    for case in cases:
        name = case.get("id", "case without id")
        bad = [field for field, kind in FIELDS.items() if not isinstance(case.get(field), kind) or not case[field]]
        if bad:
            found.append(f"{name}: missing or wrong fields {bad}")
            continue
        if ids[name] > 1:
            found.append(f"{name}: this id is used {ids[name]} times")
        if case["split"] not in ("dev", "holdout"):
            found.append(f"{name}: split must be dev or holdout")
        splits[case["group"]].add(case["split"])
        good, reasons = grade(case["good_answer"], case["checks"], run_code)
        if good is False:
            found.append(f"{name}: the good answer fails: {reasons}")
        if grade(SILLY, case["checks"], run_code)[0]:
            found.append(f"{name}: a silly answer passes, so the checks are too weak")
    found += [f"group {group}: similar cases are in both splits" for group, used in splits.items() if len(used) > 1]
    return found


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("cases")
    parser.add_argument("--run-code", action="store_true", help="also run the Python code in the good answers")
    args = parser.parse_args()
    cases = load(args.cases)
    found = problems(cases, args.run_code)
    print(*found, sep="\n")
    if not found:
        for field in ("category", "split"):
            print(f"{field}: " + ", ".join(f"{name} {count}" for name, count in sorted(collections.Counter(c[field] for c in cases).items())))
        print(f"{len(cases)} cases, version {version(cases)}. No problems found.")
    raise SystemExit(bool(found))
