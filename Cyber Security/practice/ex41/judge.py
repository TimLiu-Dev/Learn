"""python3 judge.py     checks starter/       python3 judge.py solution     checks the solution"""
import importlib.util
import sys
import unittest
from datetime import datetime, timedelta, timezone
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter")
spec = importlib.util.spec_from_file_location("detect", folder / "detect.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)
LOG = m.load(here / "audit.jsonl")
DAY2 = datetime(2027, 1, 19, tzinfo=timezone.utc)
MACHINES = {"ci-deploy", "api", "backup-admin"}
T0 = datetime(2027, 1, 1, tzinfo=timezone.utc)


def e(seconds, user, name, ip="203.0.113.1", target=None, error=None):
    event = {"time": T0 + timedelta(seconds=seconds), "user": user, "eventName": name, "sourceIPAddress": ip}
    return {**event, **({"target": target} if target else {}), **({"errorCode": error} if error else {})}


class Judge(unittest.TestCase):
    def test_the_alerts_of_the_real_log(self):
        found = [(t.strftime("%H:%M:%S"), rule, user) for t, rule, user in m.alerts(LOG, MACHINES, DAY2)]
        self.assertEqual([("02:14:00", "new address", "ci-deploy"), ("02:14:36", "trying around", "ci-deploy"), ("02:16:30", "new address", "backup-admin"), ("02:16:50", "log switched off", "backup-admin")], found)

    def test_limits_of_the_alerts(self):
        names = ["A", "B", "C", "D", "E"]
        slow = [e(i * 16, "sam", n, error="AccessDenied") for i, n in enumerate(names)]
        same = [e(i, "tom", "ListBuckets", error="AccessDenied") for i in range(30)]
        self.assertEqual([], m.alerts(slow, set(), T0), "Five refused calls in 64 seconds")
        self.assertEqual([], m.alerts(same, set(), T0), "Thirty times the same call is a broken script")
        self.assertEqual([], m.alerts([e(5, "sam", "StopLogging", error="AccessDenied")], set(), T0), "It did not work")
        self.assertEqual([], m.alerts([e(5, "sam", "ListUsers", "198.51.100.99")], {"api"}, T0), "People travel, machines do not")

    def test_the_trace_of_the_real_log(self):
        story = m.trace(LOG, "ci-deploy", DAY2 + timedelta(hours=2, minutes=14), {"203.0.113.50"})
        self.assertEqual(["ci-deploy", "backup-admin", "monitoring-svc"], story["identities"])
        self.assertEqual(["203.0.113.50", "203.0.113.88"], story["addresses"], "The created user came back later from another address")
        self.assertEqual(138, len(story["events"]))
        self.assertTrue(all(x["sourceIPAddress"].startswith("203.0.113.") for x in story["events"]), "The normal pipeline works at the same time. It does not belong to it")

    def test_refused_calls_give_nothing(self):
        log = [e(1, "a", "AssumeRole", target="admin", error="AccessDenied"), e(2, "admin", "ListUsers"), e(3, "a", "CreateUser", target="x", error="AccessDenied"), e(4, "x", "ListUsers", "192.0.2.1")]
        story = m.trace(log, "a", T0, {"203.0.113.1"})
        self.assertEqual((["a"], 2), (story["identities"], len(story["events"])))


unittest.main(verbosity=1)
