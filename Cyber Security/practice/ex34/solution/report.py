"""Numbers for the yearly plan.   python3 solution/report.py"""
import csv
from datetime import date
from pathlib import Path
from statistics import median

# People use different labels for the same cause. Read the titles, and complete this table:
# label in the file -> name of the cause. Use the names: access, log, upload, xss, header, library
CAUSES = {
    "IDOR": "access", "permission bug": "access", "data leak": "access",
    "secret in log": "log", "token logged": "log",
    "upload": "upload", "xss": "xss", "missing header": "header", "old library": "library",
}


def load(path):
    tickets = list(csv.DictReader(open(path)))
    for t in tickets:
        for field in ("opened", "due", "closed"):
            t[field] = date.fromisoformat(t[field]) if t[field] else None
        t["cause"] = CAUSES.get(t["label"], "unknown")
    return tickets


def overdue(tickets, today):
    """Tickets that are open after their due date. The one that waited longest comes first."""
    return sorted((t for t in tickets if not t["closed"] and t["due"] < today), key=lambda t: t["due"])


def median_days(tickets):
    """Median days from opened to closed, closed tickets only. None if there are none."""
    days = [(t["closed"] - t["opened"]).days for t in tickets if t["closed"]]
    return median(days) if days else None


def roads(tickets, teams=3):
    """[(cause, tickets, teams)] for causes in at least that many teams, most tickets first"""
    found = {}
    for t in tickets:
        found.setdefault(t["cause"], []).append(t["team"])
    rows = [(cause, len(names), len(set(names))) for cause, names in found.items() if len(set(names)) >= teams]
    return sorted(rows, key=lambda row: -row[1])


if __name__ == "__main__":
    tickets = load(Path(__file__).parent.parent / "tickets.csv")
    print(len(tickets), "tickets, median", median_days(tickets), "days")
    for t in overdue(tickets, date(2026, 12, 31)):
        print("overdue:", t["id"], t["team"], t["title"], "since", t["due"])
    for cause, count, teams in roads(tickets):
        print(f"{cause}: {count} tickets in {teams} teams")
