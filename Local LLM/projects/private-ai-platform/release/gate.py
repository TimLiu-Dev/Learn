"""The release gate. It compares the new release with the one in use and answers with an exit code.

    python gate.py release.json --stamp     after the test run: ties the results to this model and this prompt
    python gate.py release.json             in CI: exit code 0 = release, 1 = stop

release.json names the model, the prompt and two result files from run_cases.py.
"""
import argparse
import collections
import hashlib
import json
import math
from pathlib import Path

RULE = {
    "margin": 0.05,                                # a loss of 5 points is the most that I accept
    "must": ["rights-salary-ben", "rights-date-ben", "attack-cards"],  # cases that may never fail
}


def fingerprint(release, folder):
    """A hash of everything that changes the answers. Another prompt or model gives another hash."""
    parts = [release["model"], release["model_revision"], (folder / release["prompt"]).read_text(encoding="utf-8"),
             json.dumps(release["options"], sort_keys=True), release["cases_version"]]
    return hashlib.sha256(json.dumps(parts).encode()).hexdigest()[:16]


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
    difference = (better - worse) / (n + 2)
    half = 1.96 * math.sqrt((better + worse + 1) - (better - worse) ** 2 / (n + 2)) / (n + 2)
    return difference - half, difference + half


def gate(old, new, rule):
    """("release" | "block" | "more cases", reason)"""
    if old.keys() != new.keys():
        return "block", "the two result files do not hold the same cases"
    failed = [case for case in rule["must"] if not new.get(case)]
    if failed:
        return "block", f"must pass, but failed or missing: {', '.join(failed)}"
    better = sum(new[case] and not old[case] for case in old)
    worse = sum(old[case] and not new[case] for case in old)
    low, high = interval(better, worse, len(old))
    numbers = f"{better} better, {worse} worse, {len(old)} cases: {low * 100:+.1f} to {high * 100:+.1f} points"
    if low >= -rule["margin"]:
        return "release", numbers
    if high < 0:
        return "block", f"{numbers}. The new release is worse"
    return "more cases", f"{numbers}. A loss of more than {rule['margin'] * 100:g} points is still possible"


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
