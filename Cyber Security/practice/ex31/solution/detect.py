"""Finds password spraying and what came after it.   python3 solution/detect.py"""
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
    result = {}
    for ip, own in failures.items():
        for first in own:
            inside = {e["user"] for e in own if first["time"] <= e["time"] < first["time"] + window}
            if len(inside) >= users:
                result[ip] = first["time"]
                break
    return result


def taken_accounts(events, sprays):
    """Sorted list of users with a successful login from a spray address, at or after the start of the spraying"""
    return sorted({e["user"] for e in events if e["event"] == "login" and e["result"] == "ok"
                   and e["ip"] in sprays and e["time"] >= sprays[e["ip"]]})


def actions_of_attacker(events, sprays, taken):
    """All events of the taken accounts that belong to the attacker, in order, without failed logins"""
    if not sprays:
        return []
    begin = min(sprays.values())
    known = {e["ip"] for e in events if e["time"] < begin}   # addresses that anybody used before the attack
    taken_at, result = {}, []
    for e in events:
        user, ip = e["user"], e["ip"]
        if user not in taken or e["time"] < begin:
            continue
        from_spray = ip in sprays and e["time"] >= sprays[ip]
        from_new_place = user in taken_at and ip not in known
        if (from_spray or from_new_place) and not (e["event"] == "login" and e["result"] != "ok"):
            taken_at.setdefault(user, e["time"])
            result.append(e)
    return result


if __name__ == "__main__":
    events = load(Path(__file__).parent.parent / "access.jsonl")
    sprays = spray_addresses(events)
    print("Spraying from:", {ip: str(t) for ip, t in sprays.items()})
    taken = taken_accounts(events, sprays)
    print("Taken over:", taken)
    for e in actions_of_attacker(events, sprays, taken):
        more = {k: v for k, v in e.items() if k in ("rows", "cents")}
        print(e["time"].strftime("%d %b %H:%M:%S"), e["user"], e["event"], e["result"], e["ip"], more or "")
