"""Finds service accounts that do something their design does not know.   python3 starter/watch.py

watch(events, world) returns [(time, service account, problem)] in the order of the log, each pair of account and problem once:
  "outside of the cluster"    the address is not in 10.0.0.0/8. The token was stolen
  "touches ASSET"             the account uses, or tries to use, the resource of an asset that no Deployment with this account needs.
                              Refused tries count, too. They are the earliest sign
A resource belongs to an asset if it is in the same bucket (the text up to the first /), or is exactly the same.
"""
import json
from pathlib import Path


def watch(events, world):
    return []


if __name__ == "__main__":
    here = Path(__file__).parent
    world = {name: json.loads((here / "world" / f"{name}.json").read_text()) for name in ("cluster", "cloud", "needs")}
    for line in watch([json.loads(x) for x in (here.parent / "audit.jsonl").read_text().splitlines()], world):
        print(*line)
