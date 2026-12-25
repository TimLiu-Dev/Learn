"""Reads the audit log, and tells the story of the attack.   python3 solution/detect.py"""
import json
from datetime import datetime, timedelta
from pathlib import Path

GIVES = ("CreateAccessKey", "CreateLoginProfile", "AssumeRole")   # the attacker gets the identity in "target"


def load(path):
    events = [json.loads(line) for line in Path(path).read_text().splitlines()]
    for e in events:
        e["time"] = datetime.fromisoformat(e["eventTime"].replace("Z", "+00:00"))
    return events


def alerts(events, machines, learn_until):
    """[(time, rule, user)] in the order of time, with three rules:
      "log switched off"   StopLogging, DeleteTrail or UpdateTrail that worked, by anybody
      "new address"        an identity from `machines` with an address that it did not use before learn_until.
                           Once for each pair of identity and address, and only after learn_until
      "trying around"      at least 5 different eventNames with errorCode by one user within 60 seconds. Once per user, at
                           the time when the fifth one happens
    """
    known = {(e["user"], e["sourceIPAddress"]) for e in events if e["time"] < learn_until}
    refused, reported, found = {}, set(), []
    for e in events:
        user, name, error = e["user"], e["eventName"], e.get("errorCode")
        if name in ("StopLogging", "DeleteTrail", "UpdateTrail") and not error:
            found.append((e["time"], "log switched off", user))
        pair = (user, e["sourceIPAddress"])
        if user in machines and e["time"] >= learn_until and pair not in known:
            known.add(pair)
            found.append((e["time"], "new address", user))
        if error:
            recent = [(t, n) for t, n in refused.get(user, []) if t > e["time"] - timedelta(seconds=60)] + [(e["time"], name)]
            refused[user] = recent
            if len({n for _, n in recent}) >= 5 and user not in reported:
                reported.add(user)
                found.append((e["time"], "trying around", user))
    return found


def trace(events, start, since, addresses):
    """The attacker controls `start` from `since` on, and works from `addresses`. Machines and people also use their own
    identities normally, so only events from these addresses count. New identities as in the lesson. But whatever a newly
    CREATED user (CreateUser) does belongs to the attacker, from every address.
    Returns {"identities": [...], "addresses": sorted list, also of the created users, "events": [...]}"""
    identities, created, places, found = [start], set(), set(addresses), []
    for e in events:
        user = e["user"]
        if e["time"] < since or user not in identities and user not in created:
            continue
        if user not in created and e["sourceIPAddress"] not in places:
            continue
        if user in created:
            places.add(e["sourceIPAddress"])
        found.append(e)
        target = e.get("target")
        if e.get("errorCode") or not target:
            continue
        if e["eventName"] == "CreateUser":
            created.add(target)
        if e["eventName"] in GIVES and target not in identities:
            identities.append(target)
    return {"identities": identities, "addresses": sorted(places), "events": found}


if __name__ == "__main__":
    log = load(Path(__file__).parent.parent / "audit.jsonl")
    found = alerts(log, {"ci-deploy", "api", "backup-admin"}, log[0]["time"] + timedelta(days=1))
    for time, rule, user in found:
        print("ALERT", time.strftime("%d %b %H:%M:%S"), rule, user)
    if found:
        story = trace(log, found[0][2], found[0][0], {"203.0.113.50"})
        print("Identities:", story["identities"], "Addresses:", story["addresses"])
        last = None
        for e in story["events"]:
            line = (e["user"], e["eventName"], e.get("target", ""), e.get("errorCode", ""))
            if line != last:
                print(e["time"].strftime("%H:%M:%S"), *line)
            last = line
