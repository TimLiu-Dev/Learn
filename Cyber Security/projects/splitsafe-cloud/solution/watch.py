"""Finds service accounts that do something their design does not know.   python3 solution/watch.py

watch(events, world) returns [(time, service account, problem)] in the order of the log, each pair of account and problem once:
  "outside of the cluster"    the address is not in 10.0.0.0/8. The token was stolen
  "touches ASSET"             the account uses, or tries to use, the resource of an asset that no Deployment with this account needs.
                              Refused tries count, too. They are the earliest sign
A resource belongs to an asset if it is in the same bucket (the text up to the first /), or is exactly the same.
"""
import json
from ipaddress import ip_address, ip_network
from pathlib import Path


def watch(events, world):
    needed = {}
    for o in world["cluster"]["items"]:
        if o["kind"] == "Deployment":
            account = f"{o['metadata']['namespace']}:{o['spec']['template']['spec'].get('serviceAccountName', 'default')}"
            needed.setdefault(account, set()).update(world["needs"].get(o["metadata"]["name"], []))
    owner = {a["resource"].split("/")[0]: name for name, a in world["cloud"]["assets"].items() if "resource" in a}

    seen, found = set(), []
    for e in events:
        account, asset = e["serviceAccount"], owner.get(e["resource"].split("/")[0])
        problems = []
        if ip_address(e["ip"]) not in ip_network("10.0.0.0/8"):
            problems.append("outside of the cluster")
        if asset and asset not in needed.get(account, set()):
            problems.append(f"touches {asset}")
        for problem in problems:
            if (account, problem) not in seen:
                seen.add((account, problem))
                found.append((e["time"], account, problem))
    return found


if __name__ == "__main__":
    here = Path(__file__).parent
    world = {name: json.loads((here / "world" / f"{name}.json").read_text()) for name in ("cluster", "cloud", "needs")}
    for line in watch([json.loads(x) for x in (here.parent / "audit.jsonl").read_text().splitlines()], world):
        print(*line)
