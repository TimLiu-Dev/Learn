#!/usr/bin/env python3
"""Compare two result files from Lesson 19 and apply your rule.

    python3.11 compare.py old.jsonl new.jsonl facts.json        your decide.py
    python3.11 compare.py old.jsonl new.jsonl facts.json --must extract-crash-1,code-slug-1

facts.json: {"old": {"speed": 117}, "new": {"licence_ok": true, "gb": 58, "smoke_ok": true, "speed": 74, "ttft": 5.2}}
"""
import argparse
import collections
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from decide import RULE, decide, sign_test


def read(path):
    """{case: part of the runs that passed}, cases version, model"""
    rows = [json.loads(line) for line in Path(path).read_text(encoding="utf-8").splitlines()]
    runs = collections.defaultdict(list)
    for row in rows:
        if row["passed"] is not None:
            runs[row["case"]].append(row["passed"])
    return {case: sum(results) / len(results) for case, results in runs.items()}, {row["cases_version"] for row in rows}, rows[0]["model"]


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("old")
    parser.add_argument("new")
    parser.add_argument("facts")
    parser.add_argument("--must", default="", help="cases that the new model must pass, with commas")
    args = parser.parse_args()
    (old, old_version, old_name), (new, new_version, new_name) = read(args.old), read(args.new)
    if old_version != new_version or old.keys() != new.keys():
        raise SystemExit(f"Not comparable: case versions {old_version} and {new_version}, {len(old)} and {len(new)} cases. Run both models on the same file.")
    better = [case for case in old if new[case] > old[case]]
    worse = [case for case in old if new[case] < old[case]]
    must = [case for case in args.must.split(",") if case]
    if unknown := set(must) - new.keys():
        raise SystemExit(f"--must: these cases do not exist: {sorted(unknown)}")
    facts = json.loads(Path(args.facts).read_text(encoding="utf-8"))
    facts["new"]["must_failed"] = [case for case in must if new[case] < 1]
    decision, reason = decide(RULE, facts["old"], facts["new"], len(better), len(worse))
    print(f"| | {old_name} | {new_name} |\n|---|---|---|")
    print(f"| Cases passed, version {old_version.pop()} | {sum(old.values()):g} of {len(old)} | {sum(new.values()):g} of {len(new)} |")
    print(f"| Solved only (or more often) by this one | {', '.join(worse) or 'none'} | {', '.join(better) or 'none'} |")
    print(f"\n{len(better)} to {len(worse)}, p = {sign_test(len(better), len(worse)):.3f}")
    print(f"Decision: {decision}. {reason}")
