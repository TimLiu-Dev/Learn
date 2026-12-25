"""Looks for open doors in a cloud setup.   python3 solution/review.py

Return a sorted list of texts, each "name: problem", with exactly these problems:
  "path from the internet: internet > ... > db"   the shortest path to the part db. Wanted: load-balancer on 443
  "public customer data"      a bucket with data "customer", with "*" in read, and without block_public_access
  "no public access block"    a bucket with data "customer", and without block_public_access
  "not encrypted"             a bucket with data "customer" that is not encrypted
  "shared with everybody"     a snapshot that has "all" in shared_with
  "imdsv2 is optional"        a machine with a role, where imdsv2 is not "required"
"""
import json
from collections import deque
from pathlib import Path


def review(setup):
    problems = []
    way = path(setup["rules"], "db")
    if way:
        problems.append("db: path from the internet: " + " > ".join(way))
    for bucket in setup["buckets"]:
        if bucket["data"] != "customer":
            continue
        if not bucket["block_public_access"]:
            problems.append(f"{bucket['name']}: no public access block")
            if "*" in bucket["read"]:
                problems.append(f"{bucket['name']}: public customer data")
        if not bucket["encrypted"]:
            problems.append(f"{bucket['name']}: not encrypted")
    problems += [f"{s['name']}: shared with everybody" for s in setup["snapshots"] if "all" in s["shared_with"]]
    problems += [f"{m['name']}: imdsv2 is optional" for m in setup["machines"] if m["role"] and m["imdsv2"] != "required"]
    return sorted(problems)


def path(rules, target):
    everybody = ("0.0.0.0/0", "::/0")
    ways = [("internet" if r["from"] in everybody else r["from"], r["to"]) for r in rules
            if not (r["to"] == "load-balancer" and r["port"] == 443 and r["from"] in everybody)]
    queue, seen = deque([["internet"]]), {"internet"}
    while queue:
        current = queue.popleft()
        if current[-1] == target:
            return current
        for start, end in ways:
            if start == current[-1] and end not in seen:
                seen.add(end)
                queue.append(current + [end])
    return None


if __name__ == "__main__":
    for problem in review(json.loads((Path(__file__).parent / "setup.json").read_text())):
        print(problem)
