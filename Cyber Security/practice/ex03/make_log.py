"""Writes an access log with normal traffic and two attacks. The same seed always gives the same log."""
import random
from datetime import datetime, timedelta

NAMES = "ana ben cleo dora eli fay gus hana ivo jana kai lena milo nora omar pia quin rosa sven tara uma vito wanda xena yann zoe".split()


def make(seed):
    """Returns (lines, expected), where expected maps each attacker to its victims."""
    rnd = random.Random(seed)
    day = datetime(2026, 12, 1)
    events = []

    def add(when, ip, text, status):
        events.append((when, f"{when:%Y-%m-%dT%H:%M:%S}Z {ip} {text} {status}"))

    def login(when, ip, user, status):
        add(when, ip, f"POST /login user={user}", status)

    for i, user in enumerate(NAMES):  # normal people at home: sometimes a wrong password first
        ip, when = f"203.0.113.{20 + i}", day + timedelta(hours=7, minutes=rnd.randrange(700))
        for _ in range(rnd.choice([0, 0, 0, 1, 4])):
            login(when, ip, user, 401)
            when += timedelta(seconds=rnd.randrange(5, 30))
        login(when, ip, user, 200)
        for _ in range(rnd.randrange(50, 80)):
            when += timedelta(seconds=rnd.randrange(1, 300))
            add(when, ip, f"GET /receipts/{rnd.randrange(1000, 1400)}", rnd.choice([200, 200, 200, 200, 404]))
    for i, user in enumerate(rnd.sample(NAMES, 9)):  # an office: many people behind one address, spread over the day
        when = day + timedelta(hours=8, minutes=50 * i + rnd.randrange(20))
        login(when, "192.0.2.50", user, 401)
        login(when + timedelta(seconds=20), "192.0.2.50", user, 200)

    expected = {}
    for net, hour, tries, wins in ((100, 3, 22, 2), (101, 22, 7, 0)):  # the attacks
        ip = f"198.51.{net}.{rnd.randrange(2, 250)}"
        when, users = day + timedelta(hours=hour, minutes=rnd.randrange(50)), rnd.sample(NAMES, tries)
        victims = users[-wins:] if wins else []
        for user in users:
            login(when, ip, user, 200 if user in victims else 401)
            when += timedelta(seconds=rnd.randrange(1, 9))
        for user in victims:
            add(when, ip, f"GET /receipts/{rnd.randrange(1000, 1400)}", 200)
            when += timedelta(seconds=2)
        expected[ip] = sorted(victims)
    return [line for _, line in sorted(events)], expected


if __name__ == "__main__":
    lines, _ = make(2027)
    with open("access.log", "w") as log:
        log.write("\n".join(lines) + "\n")
    print(len(lines), "lines")
