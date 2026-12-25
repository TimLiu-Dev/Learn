"""python3 judge.py     checks starter/       python3 judge.py solution     checks the solution"""
import copy
import importlib.util
import json
import sys
import unittest
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter")
spec = importlib.util.spec_from_file_location("review", folder / "review.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)
MINE = json.loads((folder / "setup.json").read_text())
GOOD = {"machines": [{"name": "app", "imdsv2": "required", "role": "api"}],
        "rules": [{"to": "load-balancer", "port": 443, "from": "0.0.0.0/0"}, {"to": "app", "port": 8080, "from": "load-balancer"}, {"to": "db", "port": 5432, "from": "app"}],
        "buckets": [{"name": "photos", "data": "customer", "block_public_access": True, "read": ["role:api"], "encrypted": True}, {"name": "site", "data": "public", "block_public_access": False, "read": ["*"], "encrypted": False}],
        "snapshots": [{"name": "monday", "data": "customer", "shared_with": ["account:backup"]}]}


def changed(change):
    setup = copy.deepcopy(GOOD)
    change(setup)
    return m.review(setup)


class Tool(unittest.TestCase):
    def test_a_good_setup_is_quiet(self):
        self.assertEqual([], m.review(GOOD), "The website is public on purpose")

    def test_each_single_problem(self):
        for change, expected in [
            (lambda s: s["buckets"][0].update(block_public_access=False), ["photos: no public access block"]),
            (lambda s: s["buckets"][0].update(block_public_access=False, read=["*"]), ["photos: no public access block", "photos: public customer data"]),
            (lambda s: s["buckets"][0].update(read=["*"]), []),
            (lambda s: s["buckets"][0].update(encrypted=False), ["photos: not encrypted"]),
            (lambda s: s["snapshots"][0].update(shared_with=["all"]), ["monday: shared with everybody"]),
            (lambda s: s["machines"][0].update(imdsv2="optional"), ["app: imdsv2 is optional"]),
            (lambda s: s["machines"][0].update(imdsv2="optional", role=None), []),
        ]:
            self.assertEqual(expected, changed(change))

    def test_paths(self):
        rule = lambda to, port, source: {"to": to, "port": port, "from": source}
        for more, expected in [
            ([rule("db", 5432, "::/0")], "internet > db"),
            ([rule("helper", 22, "0.0.0.0/0"), rule("app", 22, "helper")], "internet > helper > app > db"),
            ([rule("load-balancer", 22, "0.0.0.0/0")], "internet > load-balancer > app > db"),
            ([rule("db", 5432, "10.0.0.0/8"), rule("x", 1, "y"), rule("y", 1, "x")], None),
        ]:
            self.assertEqual([f"db: path from the internet: {expected}"] if expected else [], changed(lambda s: s["rules"].extend(more)))


class Setup(unittest.TestCase):
    """Your setup.json after the repair"""

    def test_no_open_doors(self):
        self.assertEqual([], m.review(MINE))

    def test_the_app_still_works(self):
        ways = {(r["from"], r["to"]) for r in MINE["rules"]}
        for way in [("0.0.0.0/0", "load-balancer"), ("load-balancer", "app"), ("app", "db")]:
            self.assertIn(way, ways, "The app needs this way")
        buckets = {b["name"]: b for b in MINE["buckets"]}
        self.assertIn("role:api", buckets["splitsafe-photos"]["read"], "The API has to read the photos")
        self.assertNotIn("*", buckets["splitsafe-photos"]["read"], "Repair the cause, too, not only the block above it")
        self.assertIn("*", buckets["splitsafe-website"]["read"], "The website is for everybody")
        self.assertEqual("customer", buckets["splitsafe-photos"]["data"], "Changing the label is no repair")
        self.assertEqual(3, len(buckets))


unittest.main(verbosity=1)
