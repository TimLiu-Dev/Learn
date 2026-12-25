"""Checks a Terraform plan.   python3 starter/policy.py plans/change.json     exit code 1: blocked

check(plan, exceptions, today) returns (block, warn), two lists of texts "ADDRESS: message", in the order of the plan.

Block
  aws_s3_bucket_public_access_block   one of the four settings block_public_acls, block_public_policy, ignore_public_acls,
                                      restrict_public_buckets is not true   -> "set all four settings to true"
  aws_security_group_rule             type ingress from 0.0.0.0/0 or ::/0. Allowed: from_port and to_port are both 443, and
                                      the address begins with aws_security_group_rule.load_balancer
                                                                            -> "name the network instead of the whole internet"
  aws_iam_role_policy                 policy is a JSON text. A statement with Effect Allow and Action * (text or list)
                                                                            -> "name the actions that are needed"
  aws_db_instance                     publicly_accessible is true           -> "set publicly_accessible = false"
  aws_db_instance                     is deleted or replaced                -> "this deletes a database. A second person must confirm it"
Warn
  Every other value from above that is unknown (true in after_unknown)      -> "FIELD is not known yet, check it by hand"

A resource is only checked if it exists afterwards, except for the deletion rule. no-op and read are left out.
exceptions: [{"address", "message", "reason", "owner", "until"}]. A complete one that fits address and message, and is not over,
moves the text from block to warn. All other exceptions change nothing.
"""
import json
import sys
from datetime import date
from pathlib import Path


def check(plan, exceptions, today):
    block, warn = [], []
    for entry in plan["resource_changes"]:
        after = entry["change"]["after"]
        if entry["type"] == "aws_db_instance" and after["publicly_accessible"]:
            block.append(f"{entry['address']}: set publicly_accessible = false")
    return block, warn


if __name__ == "__main__":
    here = Path(__file__).parent
    block, warn = check(json.loads(Path(sys.argv[1]).read_text()), json.loads((here / "exceptions.json").read_text()), date.today())
    for text in block:
        print("BLOCK", text)
    for text in warn:
        print("warn ", text)
    sys.exit(1 if block else 0)
