"""python3 judge.py            checks starter/detect.py        python3 judge.py solution   checks the solution"""
import importlib.util
import sys
import unittest
from datetime import datetime, timedelta, timezone
from pathlib import Path

here = Path(__file__).parent
folder = sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter"
spec = importlib.util.spec_from_file_location("detect", here / folder / "detect.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
EVENTS = module.load(here / "access.jsonl")
T0 = datetime(2026, 1, 1, tzinfo=timezone.utc)


def e(seconds, user, ip="203.0.113.1", result="wrong_password", event="login"):
    return {"time": T0 + timedelta(seconds=seconds), "event": event, "user": user, "ip": ip, "result": result}


class Judge(unittest.TestCase):
    def setUp(self):
        self.sprays = module.spray_addresses(EVENTS)
        self.taken = module.taken_accounts(EVENTS, self.sprays)

    def test_both_attack_addresses_and_no_office(self):
        self.assertEqual({"203.0.113.9", "203.0.113.77"}, set(self.sprays), "198.51.100.10 is an office with many people")

    def test_the_start_time(self):
        self.assertEqual("02:11", self.sprays["203.0.113.77"].strftime("%H:%M"))
        late = [e(0, "x")] + [e(9000 + i, f"u{i}") for i in range(10)]
        self.assertEqual({"203.0.113.1": T0 + timedelta(seconds=9000)}, module.spray_addresses(late))

    def test_one_user_with_many_errors_is_no_spraying(self):
        self.assertEqual({}, module.spray_addresses([e(i, "ana") for i in range(50)]))

    def test_the_taken_accounts(self):
        self.assertEqual(["user042", "user217", "user305"], self.taken)

    def test_what_the_attacker_did(self):
        actions = module.actions_of_attacker(EVENTS, self.sprays, self.taken)
        self.assertEqual(["login user042", "login user217", "login user305", "export user217", "email_changed user305", "login user305", "payment user305", "payment user305"],
                         [f"{a['event']} {a['user']}" for a in actions])

    def test_the_owner_at_home_is_not_the_attacker(self):
        log = [e(0, "ana", "192.0.2.5", "ok")] + [e(100 + i, f"u{i}") for i in range(10)] + [e(120, "ana", result="ok"), e(200, "ana", "192.0.2.5", "ok", "read")]
        sprays = module.spray_addresses(log)
        self.assertEqual([120], [(a["time"] - T0).seconds for a in module.actions_of_attacker(log, sprays, ["ana"])])

    def test_a_quiet_log(self):
        self.assertEqual(({}, [], []), (module.spray_addresses([]), module.taken_accounts([], {}), module.actions_of_attacker([], {}, [])))


unittest.main(verbosity=1)
