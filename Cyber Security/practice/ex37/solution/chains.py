"""Who can become an administrator?   python3 solution/chains.py

account.json: users and roles, each with policies. A role also has "trusts" (who may become this role), and
"runs_in" (which services of the cloud may run with it). The format is a little simpler than the real one.
"""
import json
import re
from collections import deque
from pathlib import Path


def allowed(policies, action, resource):
    """No by default, a fitting Allow opens, a fitting Deny always wins. * and ? are patterns, actions ignore capitals."""
    fitting = [p["Effect"] for p in policies if fits(p["Action"], action, re.IGNORECASE) and fits(p["Resource"], resource)]
    return "Allow" in fitting and "Deny" not in fitting


def fits(patterns, text, flags=0):
    for pattern in [patterns] if isinstance(patterns, str) else patterns:
        if re.fullmatch(re.escape(pattern).replace(r"\*", ".*").replace(r"\?", "."), text, flags | re.DOTALL):
            return True
    return False


def next_steps(account, me):
    """All identities that `me` can act as, in one step: {name: reason}
      "assume"   sts:AssumeRole on this role, and the role trusts `me`
      "pass"     iam:PassRole on this role, and lambda:CreateFunction and lambda:InvokeFunction,
                 and the role may run in lambda.amazonaws.com
      "new key"  iam:CreateAccessKey on this user
    """
    policies, steps = account[me]["policies"], {}
    builds = allowed(policies, "lambda:CreateFunction", "*") and allowed(policies, "lambda:InvokeFunction", "*")
    for name, other in account.items():
        if name == me:
            continue
        if name.startswith("user:"):
            if allowed(policies, "iam:CreateAccessKey", name):
                steps[name] = "new key"
        elif me in other["trusts"] and allowed(policies, "sts:AssumeRole", name):
            steps[name] = "assume"
        elif builds and "lambda.amazonaws.com" in other.get("runs_in", []) and allowed(policies, "iam:PassRole", name):
            steps[name] = "pass"
    return steps


def chain(account, start, goal="role:admin"):
    """The shortest way, for example ["user:x", "role:y", "role:admin"], or None"""
    queue, seen = deque([[start]]), {start}
    while queue:
        way = queue.popleft()
        if way[-1] == goal:
            return way
        for name in next_steps(account, way[-1]):
            if name not in seen:
                seen.add(name)
                queue.append(way + [name])
    return None


if __name__ == "__main__":
    account = json.loads((Path(__file__).parent / "account.json").read_text())
    for name in account:
        way = chain(account, name)
        if way and len(way) > 1:
            print(" -> ".join(way))
