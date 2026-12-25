"""Creates events.jsonl for the practice incident. Always the same content. All names and addresses are invented."""
import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

rnd = random.Random(36)
day = datetime(2027, 2, 5, tzinfo=timezone.utc)
events = []


def add(at, kind, account, ip, result="ok", **more):
    events.append((at, {"type": kind, "account": account, "ip": ip, "result": result, **more}))


def at(h, m, s=0):
    return day + timedelta(hours=h, minutes=m, seconds=s)


for _ in range(420):   # a normal day
    user = rnd.randint(1, 90)
    when = day + timedelta(hours=rnd.uniform(6, 20.7))
    kind, result = rnd.choices([("login", "ok"), ("login", "wrong_password"), ("link_opened", "ok"), ("proposal_confirmed", "ok")], [5, 1, 3, 1])[0]
    add(when, kind, f"user {user}" if kind != "link_opened" else "visitor", f"192.0.2.{user}", result, **({"group": rnd.randint(13, 60)} if kind == "link_opened" else {}))

add(at(9, 12), "link_created", "user 1", "192.0.2.1", group=7)           # Ana, at home
add(at(9, 15), "link_opened", "visitor", "192.0.2.61", group=7)          # a friend
for n in range(34):                                                      # the attacker tries accounts
    add(at(18, 2, n * 4), "login", f"user {100 + n}", "203.0.113.9", "wrong_password")
add(at(18, 3, 30), "login", "user 1", "203.0.113.9")                     # and gets into Ana's account
add(at(18, 4, 10), "link_created", "user 1", "203.0.113.9", group=7)
add(at(18, 4, 40), "link_created", "user 1", "203.0.113.9", group=12)
for n in range(212):                                                     # the link is in a forum now
    add(at(19, 30) + timedelta(seconds=rnd.uniform(0, 4200)), "link_opened", "visitor", f"198.51.100.{rnd.randint(1, 180)}", group=12)
add(at(18, 6), "proposal_confirmed", "user 1", "203.0.113.9", "not_enough_money", cents=50000)
add(at(18, 6, 20), "proposal_confirmed", "user 1", "203.0.113.9", cents=9900)

events.sort(key=lambda e: e[0])
with open(Path(__file__).parent / "events.jsonl", "w") as f:
    for when, data in events:
        f.write(json.dumps({"at": when.strftime("%Y-%m-%dT%H:%M:%SZ"), **data}) + "\n")
print(len(events), "lines")
