#!/usr/bin/env python3
"""Two DORA metrics from Git history: how often you deploy, and how long a change waits.

Run in the repo root: python3 scripts/dora.py --env prod --days 30
A deploy is any commit on the current branch that touches gitops/orders/<env>.
"""
import argparse
import statistics
import subprocess


def git(*args: str) -> str:
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True, timeout=30).stdout


def commit_times(path: str, days: int) -> list[int]:
    return sorted(int(t) for t in git("log", f"--since={days} days ago", "--format=%ct", "--", path).split())


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--env", default="prod")
    parser.add_argument("--days", type=int, default=30)
    args = parser.parse_args()

    deploys = commit_times(f"gitops/orders/{args.env}", args.days)
    changes = commit_times("app", args.days)
    print(f"Deployments to {args.env}: {len(deploys)} in {args.days} days")

    waits = []
    for change in changes:
        shipped = next((d for d in deploys if d >= change), None)
        if shipped is not None:
            waits.append((shipped - change) / 3600)
    if waits:
        print(f"Median change lead time: {statistics.median(waits):.1f} hours ({len(waits)} changes)")
    else:
        print("Median change lead time: no shipped changes yet")


if __name__ == "__main__":
    main()
