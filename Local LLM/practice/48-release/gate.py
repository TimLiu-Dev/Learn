"""The release gate. It compares the new release with the one in use and answers with an exit code.

YOUR TASK: complete the three functions marked TODO. Two of them are from the lab.
    python -m pytest -q test_gate.py

    python gate.py release.json --stamp     after the test run: ties the results to this model and this prompt
    python gate.py release.json             in CI: exit code 0 = release, 1 = stop

release.json names the model, the prompt and two result files from run_cases.py (Lesson 19).
"""
import argparse
import collections
import hashlib
import json
import math
from pathlib import Path

RULE = {
    "margin": 0.05,                                # a loss of 5 points is the most that I accept
    "must": ["extract-crash-1", "refuse-delete"],  # cases that may never fail
}


def fingerprint(release, folder):
    """A hash of everything that changes the answers. Another prompt or model gives another hash."""
    # TODO 1: put model, model_revision, the TEXT of the prompt file, options and cases_version into a list,
    # make one string of it with json.dumps, and return the first 16 characters of its SHA-256 hash.
    raise NotImplementedError("fingerprint")


def read_results(path):
    """{case: did it pass in more than half of the runs?} and the set of (model, version of the cases)."""
    runs, about = collections.defaultdict(list), set()
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        row = json.loads(line)
        runs[row["case"]].append(row["passed"] is True)
        about.add((row["model"], row["cases_version"]))
    return {case: sum(passed) > len(passed) / 2 for case, passed in runs.items()}, about


def interval(better, worse, n):
    """95% interval for (new pass rate - old pass rate), if both ran the same n cases (Agresti and Min, 2005)."""
    raise NotImplementedError("interval")  # TODO 2


def gate(old, new, rule):
    """("release" | "block" | "more cases", reason)"""
    # TODO 3, in this order: different cases -> block, a failed "must" case -> block (its name in the reason),
    # lower end of the interval at -margin or above -> release, upper end below 0 -> block, everything else -> more cases.
    raise NotImplementedError("gate")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("release")
    parser.add_argument("--stamp", action="store_true")
    a = parser.parse_args()
    path = Path(a.release)
    release = json.loads(path.read_text(encoding="utf-8"))
    now = fingerprint(release, path.parent)
    if a.stamp:
        release["tested"] = now
        path.write_text(json.dumps(release, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"Stamped {now}")
        raise SystemExit
    (old, about_old), (new, about_new) = read_results(path.parent / release["results_old"]), read_results(path.parent / release["results_new"])
    if release.get("tested") != now:
        decision, reason = "block", "model, prompt, options or cases changed after the test run. Run the cases again"
    elif about_new != {(release["model"], release["cases_version"])}:
        decision, reason = "block", f"the new results belong to {about_new}"
    elif {version for _, version in about_old} != {release["cases_version"]}:
        decision, reason = "block", "the old results come from another version of the cases"
    else:
        decision, reason = gate(old, new, RULE)
    print(f"{decision.upper()}: {reason}")
    raise SystemExit(0 if decision == "release" else 1)
