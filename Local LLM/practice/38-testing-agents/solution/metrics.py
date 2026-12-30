"""Numbers from repeated runs. A run is a dict: task, right, tokens, steps, reason."""
from collections import defaultdict
from math import comb


def by_task(runs):
    groups = defaultdict(list)
    for run in runs:
        groups[run["task"]].append(run)
    return dict(groups)


def pass_all(runs, k):
    """pass^k: the chance that k runs of the same task are all right, as an average over the tasks."""
    chances = []
    for group in by_task(runs).values():
        right = sum(r["right"] for r in group)
        chances.append(comb(right, k) / comb(len(group), k))
    return sum(chances) / len(chances)


def label(group):
    """stable, flaky or broken"""
    right = sum(r["right"] for r in group)
    return "stable" if right == len(group) else "broken" if right == 0 else "flaky"


def tokens_per_solved(runs):
    """All tokens, also those of failed runs, divided by the number of right runs."""
    right = sum(r["right"] for r in runs)
    return sum(r["tokens"] for r in runs) / right if right else float("inf")


def regressions(old, new):
    """Tasks that were stable before and are not stable now. A missing task counts as a regression too."""
    before, after = by_task(old), by_task(new)
    return sorted(t for t, group in before.items() if label(group) == "stable" and (t not in after or label(after[t]) != "stable"))
