"""python3 judge.py            checks starter/triage.py        python3 judge.py solution   checks the solution"""
import copy
import importlib.util
import json
import sys
import unittest
from datetime import date
from pathlib import Path

here = Path(__file__).parent
folder = sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter"
spec = importlib.util.spec_from_file_location("triage", here / folder / "triage.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
DATA = {n: json.loads((here / "data" / f"{n}.json").read_text()) for n in ("sbom", "vulnerabilities", "decisions")}


def run(change=lambda d: None, today=date(2026, 12, 24)):
    d = copy.deepcopy(DATA)
    change(d)
    return module.triage(d["sbom"], d["vulnerabilities"], d["decisions"], today)


def when(result):
    return {r["id"][-3:]: r["when"] for r in result}


class Judge(unittest.TestCase):
    def test_versions_are_numbers(self):
        self.assertTrue(module.version("2.9.8") < module.version("2.10"))
        self.assertTrue(module.version("3.0") == module.version("3.0.0"))

    def test_only_affected_versions_appear(self):
        self.assertNotIn("003", when(run()), "http-lib 4.12.0 is newer than the repair 4.9.3")
        self.assertNotIn("008", when(run()), "json-lib 2.9.8 is older than the version that introduced this")

    def test_the_plan(self):
        self.assertEqual({"001": "this month", "002": "today", "004": "note", "005": "note", "006": "today", "007": "this month"}, when(run()))

    def test_old_decisions_expire(self):
        self.assertEqual("today", when(run(today=date(2027, 7, 1)))["005"], "The decision about image-tool ended on 30 June 2027")

    def test_group_and_name_must_fit(self):
        def only_the_other_logger(d):
            d["sbom"]["components"] = [c for c in d["sbom"]["components"] if c["group"] == "com.other.log"]
        self.assertEqual([], run(only_the_other_logger), "com.other.log/logger is a different library")

    def test_no_repair_is_still_affected(self):
        def newer(d):
            next(c for c in d["sbom"]["components"] if c["name"] == "json-lib")["version"] = "2.11"
        self.assertEqual("this month", when(run(newer)).get("008"))

    def test_the_most_important_comes_first(self):
        self.assertEqual(["006", "002", "007", "001", "004", "005"], [r["id"][-3:] for r in run()])

    def test_every_line_has_a_reason(self):
        self.assertTrue(all(r["reason"].strip() for r in run()))


unittest.main(verbosity=1)
