"""Checks a Terraform plan.   python3 solution/policy.py plans/change.json     exit code 1: blocked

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


EVERYBODY = {"0.0.0.0/0", "::/0"}
PUBLIC_BLOCK = ("block_public_acls", "block_public_policy", "ignore_public_acls", "restrict_public_buckets")


def check(plan, exceptions, today):
    block, warn = [], []
    for entry in plan.get("resource_changes") or []:
        address, change = entry["address"], entry["change"]
        if entry["type"] == "aws_db_instance" and "delete" in change["actions"]:
            block.append((address, "this deletes a database. A second person must confirm it"))
        if change.get("after") is None or change["actions"] in (["no-op"], ["read"]):
            continue
        rule = RULES.get(entry["type"])
        if rule:
            fields, test = rule
            unknown = change.get("after_unknown") or {}
            missing = [f for f in fields if unknown.get(f) is True]
            warn += [(address, f"{f} is not known yet, check it by hand") for f in missing]
            message = test(address, change["after"], missing)
            if message:
                block.append((address, message))

    silent = {(e["address"], e["message"]) for e in exceptions if valid(e, today)}
    moved = [b for b in block if b in silent]
    text = lambda items: [f"{address}: {message}" for address, message in items]
    return text(b for b in block if b not in silent), text(warn + moved)


def valid(e, today):
    try:
        return all(str(e.get(f) or "").strip() for f in ("address", "message", "reason", "owner")) and date.fromisoformat(e["until"]) >= today
    except (KeyError, TypeError, ValueError):
        return False


def public_block(address, after, unknown):
    if any(after.get(f) is not True for f in PUBLIC_BLOCK if f not in unknown):
        return "set all four settings to true"


def ingress(address, after, unknown):
    if after.get("type") != "ingress" or not EVERYBODY & {*(after.get("cidr_blocks") or []), *(after.get("ipv6_cidr_blocks") or [])}:
        return None
    wanted = address.startswith("aws_security_group_rule.load_balancer") and after.get("from_port") == after.get("to_port") == 443
    return None if wanted else "name the network instead of the whole internet"


def role_policy(address, after, unknown):
    if "policy" in unknown:
        return None
    statements = json.loads(after["policy"])["Statement"]
    for s in statements if isinstance(statements, list) else [statements]:
        actions = s.get("Action", [])
        if s["Effect"] == "Allow" and "*" in ([actions] if isinstance(actions, str) else actions):
            return "name the actions that are needed"


def database(address, after, unknown):
    if after.get("publicly_accessible") is True:
        return "set publicly_accessible = false"


# type: (fields that can be unknown, test)
RULES = {
    "aws_s3_bucket_public_access_block": (PUBLIC_BLOCK, public_block),
    "aws_security_group_rule": (("cidr_blocks", "ipv6_cidr_blocks"), ingress),
    "aws_iam_role_policy": (("policy",), role_policy),
    "aws_db_instance": (("publicly_accessible",), database),
}


if __name__ == "__main__":
    here = Path(__file__).parent
    block, warn = check(json.loads(Path(sys.argv[1]).read_text()), json.loads((here / "exceptions.json").read_text()), date.today())
    for text in block:
        print("BLOCK", text)
    for text in warn:
        print("warn ", text)
    sys.exit(1 if block else 0)
