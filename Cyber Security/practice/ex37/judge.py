"""python3 judge.py     checks starter/       python3 judge.py solution     checks the solution"""
import importlib.util
import json
import sys
import unittest
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter")
spec = importlib.util.spec_from_file_location("chains", folder / "chains.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)
MINE = json.loads((folder / "account.json").read_text())


def allow(action, resource="*"):
    return {"Effect": "Allow", "Action": action, "Resource": resource}


def deny(action, resource="*"):
    return {"Effect": "Deny", "Action": action, "Resource": resource}


def role(*policies, trusts=(), runs_in=()):
    return {"policies": list(policies), "trusts": list(trusts), "runs_in": list(runs_in)}


ADMIN = role(allow("*"), trusts=["user:boss"], runs_in=["lambda.amazonaws.com"])
BUILD = [allow(["lambda:CreateFunction", "lambda:InvokeFunction"])]


class Tool(unittest.TestCase):
    def test_allowed(self):
        self.assertFalse(m.allowed([], "s3:GetObject", "x"))
        self.assertTrue(m.allowed([allow(["ec2:*", "S3:get*"], ["b", "photos/*"])], "s3:GetObject", "photos/1"))
        self.assertFalse(m.allowed([allow("s3:*", "photos/*")], "s3:GetObject", "backup/1"))
        self.assertFalse(m.allowed([allow("*"), deny("s3:*")], "s3:GetObject", "x"))
        self.assertFalse(m.allowed([allow("s3:*", "a.b")], "s3:GetObject", "aXb"), "A dot is only a dot")

    def test_assume_needs_both_sides(self):
        account = {"user:a": role(allow("sts:AssumeRole")), "user:b": role(), "role:x": role(trusts=["user:a", "user:b"]), "role:y": role()}
        self.assertEqual({"role:x": "assume"}, m.next_steps(account, "user:a"), "role:y trusts nobody")
        self.assertEqual({}, m.next_steps(account, "user:b"), "role:x trusts b, but b has no right to do it")

    def test_pass_needs_all_parts(self):
        full = {"role:me": role(*BUILD, allow("iam:PassRole")), "role:admin": ADMIN, "role:vm": role(runs_in=["ec2.amazonaws.com"])}
        self.assertEqual({"role:admin": "pass"}, m.next_steps(full, "role:me"), "role:vm cannot run in lambda")
        for policies in ([allow("iam:PassRole")], BUILD, [*BUILD, allow("iam:PassRole", "role:vm")], [*BUILD, allow("iam:PassRole"), deny("lambda:Create*")]):
            self.assertEqual({}, m.next_steps({**full, "role:me": role(*policies)}, "role:me"), f"No complete way: {policies}")

    def test_new_key(self):
        self.assertEqual({"user:boss": "new key"}, m.next_steps({"role:me": role(allow("iam:CreateAccessKey", "user:boss")), "user:boss": role(), "user:x": role()}, "role:me"))

    def test_shortest_chain_and_circles(self):
        a = {"user:a": role(allow("sts:AssumeRole")), "role:b": role(allow("sts:AssumeRole"), trusts=["user:a", "role:c"]), "role:c": role(allow("sts:AssumeRole"), trusts=["role:b", "user:a"]), "role:admin": role(trusts=["role:c"]), "user:z": role()}
        self.assertEqual(["user:a", "role:c", "role:admin"], m.chain(a, "user:a"))
        self.assertIsNone(m.chain(a, "user:z"))


class Account(unittest.TestCase):
    """Your account.json after the repair"""

    def test_only_the_boss_becomes_administrator(self):
        ways = {name: m.chain(MINE, name) for name in MINE if name not in ("user:boss", "role:admin")}
        self.assertEqual({}, {n: w for n, w in ways.items() if w}, "These ways are still open")
        self.assertEqual(["user:boss", "role:admin"], m.chain(MINE, "user:boss"), "Somebody must still be able to administrate")

    def test_the_daily_work_continues(self):
        for who, action, resource in [("role:build-server", "lambda:CreateFunction", "*"), ("role:build-server", "lambda:InvokeFunction", "*"), ("role:build-server", "iam:PassRole", "role:thumbnails"),
                                      ("role:reports", "s3:GetObject", "arn:aws:s3:::splitsafe-reports/2026.csv"), ("role:api", "s3:PutObject", "arn:aws:s3:::splitsafe-photos/7/a.jpg"), ("user:intern", "sts:AssumeRole", "role:auditor")]:
            self.assertTrue(m.allowed(MINE[who]["policies"], action, resource), f"{who} needs {action} on {resource} for its work")
        self.assertIn("role:support", m.next_steps(MINE, "user:sam"))

    def test_no_dangerous_rests(self):
        self.assertFalse(m.allowed(MINE["role:api"]["policies"], "iam:PassRole", "role:admin"), "api does not use this today. If somebody removes the Deny tomorrow, the way is open")
        self.assertFalse(m.allowed(MINE["user:intern"]["policies"], "sts:AssumeRole", "role:admin"), "Only the trust of the role stops the intern. Do not rely on one side")


unittest.main(verbosity=1)
