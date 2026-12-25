"""python3 judge.py            checks starter/report.py        python3 judge.py solution   checks the solution"""
import importlib.util
import sys
import unittest
from datetime import date
from pathlib import Path

here = Path(__file__).parent
folder = sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter"
spec = importlib.util.spec_from_file_location("report", here / folder / "report.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
TICKETS = module.load(here / "tickets.csv")


def t(team, cause, opened=1, due=20, closed=None):
    return {"id": "X", "team": team, "cause": cause, "opened": date(2026, 1, opened), "due": date(2026, 1, due), "closed": closed and date(2026, 1, closed)}


class Judge(unittest.TestCase):
    def test_every_label_has_a_cause(self):
        self.assertEqual(set(), {x["label"] for x in TICKETS if x["cause"] == "unknown"}, "These labels are missing in CAUSES")

    def test_overdue(self):
        late = module.overdue(TICKETS, date(2026, 12, 31))
        self.assertEqual(6, len(late))
        self.assertEqual(sorted(x["due"] for x in late), [x["due"] for x in late], "The one that waited longest comes first")
        self.assertEqual([], module.overdue([t("a", "x", due=20)], date(2026, 1, 20)), "On the due date it is not late yet")

    def test_median(self):
        self.assertEqual(41, module.median_days(TICKETS))
        self.assertIsNone(module.median_days([t("a", "x")]))

    def test_the_pattern_behind_the_labels(self):
        found = module.roads(TICKETS)
        self.assertEqual(("access", 9, 7), tuple(found[0]) if found else None, "Three different labels hide the same cause. Read the titles.")
        self.assertEqual({"access", "log", "header"}, {row[0] for row in found})

    def test_many_tickets_in_one_team_are_no_road(self):
        self.assertEqual([], module.roads([t("a", "x")] * 20 + [t("b", "x")]))


unittest.main(verbosity=1)
