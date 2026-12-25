"""python3 judge.py     checks starter/       python3 judge.py solution     checks the solution"""
import json
import importlib.util
import sys
import unittest
from datetime import date
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter")
spec = importlib.util.spec_from_file_location("policy", folder / "policy.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)
TODAY = date(2027, 3, 1)
BAD = json.loads((here / "plans/change.json").read_text())
NET = "name the network instead of the whole internet"


def plan(kind, after, actions=("create",), unknown=None, name="x"):
    return {"resource_changes": [{"address": f"{kind}.{name}", "type": kind, "change": {"actions": list(actions), "after": after, "after_unknown": unknown or {}}}]}


class Judge(unittest.TestCase):
    def test_the_harmless_plan(self):
        self.assertEqual(([], []), m.check(json.loads((here / "plans/harmless.json").read_text()), [], TODAY))

    def test_the_dangerous_plan(self):
        block, warn = m.check(BAD, [], TODAY)
        self.assertEqual(["aws_s3_bucket_public_access_block.exports: set all four settings to true", f"aws_security_group_rule.load_balancer_admin: {NET}", f"aws_security_group_rule.db_v6: {NET}",
                          "aws_iam_role_policy.reports: name the actions that are needed", "aws_db_instance.reporting: set publicly_accessible = false",
                          "aws_db_instance.main: this deletes a database. A second person must confirm it"], block)
        self.assertEqual(["aws_iam_role_policy.late: policy is not known yet, check it by hand"], warn)

    def test_replacing_a_database_checks_both_sides(self):
        block, _ = m.check(plan("aws_db_instance", {"publicly_accessible": True}, ["create", "delete"]), [], TODAY)
        self.assertEqual(2, len(block), "It deletes the old one, and the new one is public")
        self.assertEqual(1, len(m.check(plan("aws_db_instance", None, ["delete"]), [], TODAY)[0]))

    def test_unknown_values(self):
        self.assertEqual(([], ["aws_security_group_rule.x: cidr_blocks is not known yet, check it by hand"]), m.check(plan("aws_security_group_rule", {"type": "ingress"}, unknown={"cidr_blocks": True}), [], TODAY))
        four = {"block_public_acls": True, "block_public_policy": True, "ignore_public_acls": True}
        self.assertEqual(([], ["aws_s3_bucket_public_access_block.x: restrict_public_buckets is not known yet, check it by hand"]), m.check(plan("aws_s3_bucket_public_access_block", four, unknown={"restrict_public_buckets": True}), [], TODAY))
        self.assertEqual(1, len(m.check(plan("aws_s3_bucket_public_access_block", four), [], TODAY)[0]), "Missing and not unknown: it is off")

    def test_policies_as_text_or_list(self):
        def policy(statement):
            return m.check(plan("aws_iam_role_policy", {"policy": json.dumps({"Statement": statement})}), [], TODAY)[0]
        self.assertEqual(1, len(policy({"Effect": "Allow", "Action": "*", "Resource": "x"})))
        self.assertEqual([], policy([{"Effect": "Deny", "Action": "*", "Resource": "*"}, {"Effect": "Allow", "Action": "s3:Get*", "Resource": "*"}]))

    def test_exceptions(self):
        good = {"address": "aws_security_group_rule.db_v6", "message": NET, "reason": "Test until the move", "owner": "Team Data", "until": "2027-03-01"}
        block, warn = m.check(BAD, [good], TODAY)
        self.assertEqual((5, 2), (len(block), len(warn)), "Moved from block to warn, so that people still see it")
        for change in ({"reason": ""}, {"owner": None}, {"until": "2027-02-28"}, {"until": "soon"}, {"until": None}, {"message": "*"}, {"address": "*"}):
            self.assertEqual(6, len(m.check(BAD, [{**good, **change}], TODAY)[0]), f"This exception must not count: {change}")


unittest.main(verbosity=1)
