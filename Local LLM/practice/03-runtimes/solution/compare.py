#!/usr/bin/env python3
"""Compare two saved results of test_runtime.py.

    python3.11 compare.py results/omlx.json results/llamacpp.json
"""
import json
import pathlib
import statistics
import sys


def values(result, kind, field):
    """All measured numbers of one field, for example values(result, "new", "write_speed")."""
    return [run[field] for run in result["runs"] if run["kind"] == kind and run[field] is not None]


def unfair(a, b):
    """Reasons why the two results cannot be compared. An empty list means: compare them."""
    reasons = []
    read_a, read_b = (statistics.median(values(r, "new", "read")) for r in (a, b))
    if abs(read_a - read_b) > 0.02 * max(read_a, read_b):
        reasons.append(f"different prompt length: {read_a} and {read_b} tokens")
    written_a, written_b = (statistics.median(values(r, "new", "written")) for r in (a, b))
    if abs(written_a - written_b) > 0.1 * max(written_a, written_b):
        reasons.append(f"different answer length: {written_a} and {written_b} tokens")
    for r in (a, b):
        if max(values(r, "new", "cached"), default=0) > 0.1 * read_a:
            reasons.append(f"{r['name']} took a new prompt from its cache")
        failed = [check for check, ok in r["checks"].items() if not ok]
        if failed:
            reasons.append(f"{r['name']} failed: {', '.join(failed)}")
    return reasons


def winner(a, b, more_is_better):
    """Compare two lists of numbers. Return "first", "second" or "tie".

    It is a tie if the ranges overlap, or if the medians differ by less than 5%.
    """
    if min(a) <= max(b) and min(b) <= max(a):
        return "tie"
    middle_a, middle_b = statistics.median(a), statistics.median(b)
    if abs(middle_a - middle_b) < 0.05 * max(middle_a, middle_b):
        return "tie"
    return "first" if (middle_a > middle_b) == more_is_better else "second"


def main(path_a, path_b):
    a, b = (json.loads(pathlib.Path(path).read_text()) for path in (path_a, path_b))
    for reason in unfair(a, b):
        print("CAREFUL", reason)
    print(f"{'':<34}{a['name']:>28}{b['name']:>28}   better")
    for title, kind, field, more_is_better in (
        ("first token, new text (s)", "new", "first_token_s", False),
        ("first token, same text again (s)", "again", "first_token_s", False),
        ("writing (tokens/s)", "new", "write_speed", True),
    ):
        x, y = values(a, kind, field), values(b, kind, field)
        cells = [f"{statistics.median(v):.2f} ({min(v):.2f}-{max(v):.2f})" for v in (x, y)]
        name = {"first": a["name"], "second": b["name"], "tie": "tie"}[winner(x, y, more_is_better)]
        print(f"{title:<34}{cells[0]:>28}{cells[1]:>28}   {name}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(*sys.argv[1:])
