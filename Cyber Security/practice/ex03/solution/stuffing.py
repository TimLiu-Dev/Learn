"""Usage: python3 stuffing.py LOGFILE

Prints one line for each address with failed logins for at least 5 different users within 10 minutes:
    198.51.100.7 cleo,dora        (the address, a space, then the users who logged in from there, sorted)
    198.51.100.9 -                (a minus when nobody did)
"""
import re
import sys
from collections import defaultdict
from datetime import datetime, timedelta

LOGIN = re.compile(r"^(\S+) (\S+) POST /login user=(\w+) (\d{3})$")
WINDOW = timedelta(minutes=10)
MIN_USERS = 5


def main():
    failed = defaultdict(list)  # ip -> [(time, user)]
    worked = defaultdict(set)   # ip -> {user}
    with open(sys.argv[1]) as log:
        for line in log:
            match = LOGIN.match(line.strip())
            if not match:
                continue
            time = datetime.strptime(match[1], "%Y-%m-%dT%H:%M:%SZ")
            if match[4] == "401":
                failed[match[2]].append((time, match[3]))
            elif match[4] == "200":
                worked[match[2]].add(match[3])

    for ip, attempts in failed.items():
        for start, _ in attempts:  # try every failure as the start of the window
            users = {user for time, user in attempts if start <= time < start + WINDOW}
            if len(users) >= MIN_USERS:
                print(ip, ",".join(sorted(worked[ip])) or "-")
                break


if __name__ == "__main__":
    main()
