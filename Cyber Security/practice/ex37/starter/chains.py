"""Who can become an administrator?   python3 starter/chains.py

account.json: users and roles, each with policies. A role also has "trusts" (who may become this role), and
"runs_in" (which services of the cloud may run with it). The format is a little simpler than the real one.
"""
import json
import re
from pathlib import Path


def allowed(policies, action, resource):
    """No by default, a fitting Allow opens, a fitting Deny always wins. * and ? are patterns, actions ignore capitals."""
    return any(p["Effect"] == "Allow" and p["Action"] in ("*", action) for p in policies)


def next_steps(account, me):
    """All identities that `me` can act as, in one step: {name: reason}
      "assume"   sts:AssumeRole on this role, and the role trusts `me`
      "pass"     iam:PassRole on this role, and lambda:CreateFunction and lambda:InvokeFunction,
                 and the role may run in lambda.amazonaws.com
      "new key"  iam:CreateAccessKey on this user
    """
    return {}


def chain(account, start, goal="role:admin"):
    """The shortest way, for example ["user:x", "role:y", "role:admin"], or None"""
    return None


if __name__ == "__main__":
    account = json.loads((Path(__file__).parent / "account.json").read_text())
    for name in account:
        way = chain(account, name)
        if way and len(way) > 1:
            print(" -> ".join(way))
