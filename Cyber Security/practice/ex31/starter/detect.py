"""Finds password spraying and what came after it.   python3 starter/detect.py"""
import json
from datetime import datetime, timedelta
from pathlib import Path


def load(path):
    events = [json.loads(line) for line in Path(path).read_text().splitlines()]
    for e in events:
        e["time"] = datetime.fromisoformat(e["time"].replace("Z", "+00:00"))
    return events


def spray_addresses(events, users=10, window=timedelta(minutes=5)):
    """{address: time of the first failure in the first window with that many different users}"""
    failures = {}
    for e in events:
        if e["event"] == "login" and e["result"] == "wrong_password":
            failures.setdefault(e["ip"], []).append(e)
    return {ip: list_[0]["time"] for ip, list_ in failures.items() if len(list_) >= users}


def taken_accounts(events, sprays):
    """Sorted list of users with a successful login from a spray address, at or after the start of the spraying"""
    return []


def actions_of_attacker(events, sprays, taken):
    """All events of the taken accounts that belong to the attacker, in order, without failed logins:
    from a spray address since its start, or, after the account was taken, from an address that nobody
    had used before the attack."""
    return []


if __name__ == "__main__":
    events = load(Path(__file__).parent.parent / "access.jsonl")
    sprays = spray_addresses(events)
    print("Spraying from:", {ip: str(t) for ip, t in sprays.items()})
    taken = taken_accounts(events, sprays)
    print("Taken over:", taken)
    for e in actions_of_attacker(events, sprays, taken):
        more = {k: v for k, v in e.items() if k in ("rows", "cents")}
        print(e["time"].strftime("%d %b %H:%M:%S"), e["user"], e["event"], e["result"], e["ip"], more or "")
