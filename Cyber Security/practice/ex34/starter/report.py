"""Numbers for the yearly plan.   python3 starter/report.py"""
import csv
from datetime import date
from pathlib import Path

# People use different labels for the same cause. Read the titles, and complete this table:
# label in the file -> name of the cause. Use the names: access, log, upload, xss, header, library
CAUSES = {
    "IDOR": "access",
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
    return []


def median_days(tickets):
    """Median days from opened to closed, closed tickets only. None if there are none."""
    return None


def roads(tickets, teams=3):
    """[(cause, tickets, teams)] for causes in at least that many teams, most tickets first"""
    return []


if __name__ == "__main__":
    tickets = load(Path(__file__).parent.parent / "tickets.csv")
    print(len(tickets), "tickets, median", median_days(tickets), "days")
    for t in overdue(tickets, date(2026, 12, 31)):
        print("overdue:", t["id"], t["team"], t["title"], "since", t["due"])
    for cause, count, teams in roads(tickets):
        print(f"{cause}: {count} tickets in {teams} teams")
