"""Creates access.jsonl. Always the same content, because the seed is fixed. All names and addresses are invented."""
import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

rnd = random.Random(31)
start = datetime(2026, 11, 3, tzinfo=timezone.utc)
users = [f"user{n:03}" for n in range(1, 401)]
events = []


def add(when, event, user, ip, result="ok", **more):
    events.append((when, {"event": event, "user": user, "ip": ip, "result": result, **more}))


for _ in range(3300):   # a normal life
    at = start + timedelta(hours=rnd.choice([rnd.uniform(6, 23), rnd.uniform(30, 47)]), seconds=rnd.random())
    user = rnd.choice(users)
    ip = "198.51.100.10" if rnd.random() < 0.3 else f"192.0.2.{int(user[4:]) % 250 + 1}"   # 198.51.100.10 is a large office
    add(at, *rnd.choices([("login", user, ip), ("login", user, ip, "wrong_password"), ("read", user, ip)], [3, 0.5, 6])[0])
    if rnd.random() < 0.01:
        add(at + timedelta(minutes=1), "export", user, ip, rows=rnd.randint(5, 60))

attack = start + timedelta(days=1, hours=2, minutes=11, seconds=4)   # the spraying, from two addresses
taken = {"user042": 120, "user217": 208, "user305": 291}
for n, user in enumerate(rnd.sample(users, 330)):
    ip = "203.0.113.9" if n % 2 else "203.0.113.77"
    if user not in taken:
        add(attack + timedelta(seconds=n * 0.9), "login", user, ip, "wrong_password")
for user, seconds in taken.items():
    add(attack + timedelta(seconds=seconds), "login", user, "203.0.113.9")
add(attack + timedelta(seconds=310), "export", "user217", "203.0.113.9", rows=2140)
add(attack + timedelta(seconds=420), "email_changed", "user305", "203.0.113.9")
add(attack + timedelta(hours=5), "login", "user305", "203.0.113.150")          # comes back from a new address
add(attack + timedelta(hours=5, minutes=2), "payment", "user305", "203.0.113.150", cents=48000)
add(attack + timedelta(hours=5, minutes=3), "payment", "user305", "203.0.113.150", "refused", cents=48000)

events.sort(key=lambda e: e[0])
with open(Path(__file__).parent / "access.jsonl", "w") as f:
    for when, data in events:
        f.write(json.dumps({"time": when.strftime("%Y-%m-%dT%H:%M:%SZ"), **data}) + "\n")
print(len(events), "lines")
