"""Looks for open doors in a cloud setup.   python3 starter/review.py

Return a sorted list of texts, each "name: problem", with exactly these problems:
  "path from the internet: internet > ... > db"   the shortest path to the part db. Wanted: load-balancer on 443
  "public customer data"      a bucket with data "customer", with "*" in read, and without block_public_access
  "no public access block"    a bucket with data "customer", and without block_public_access
  "not encrypted"             a bucket with data "customer" that is not encrypted
  "shared with everybody"     a snapshot that has "all" in shared_with
  "imdsv2 is optional"        a machine with a role, where imdsv2 is not "required"
"""
import json
from pathlib import Path


def review(setup):
    problems = []
    for bucket in setup["buckets"]:
        if "*" in bucket["read"]:
            problems.append(f"{bucket['name']}: public customer data")
    return problems


if __name__ == "__main__":
    for problem in review(json.loads((Path(__file__).parent / "setup.json").read_text())):
        print(problem)
