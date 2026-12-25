"""Turns an SBOM, a list of vulnerabilities and earlier decisions into a plan."""
import json
import sys
from datetime import date
from pathlib import Path


def version(text):
    """'2.10' -> something that can be compared correctly"""
    return text


def triage(sbom, vulnerabilities, decisions, today):
    """Returns a list of dicts with id, package, when and reason. The first entry is the most important one.

    when is one of:
      "today"       it affects us, and it is in KEV, or EPSS is 0.5 or higher
      "this month"  it affects us
      "note"        only in tests (scope "excluded"), or there is a decision "not_affected" that has not expired
    Vulnerabilities that do not affect our version do not appear at all.
    A component fits only if group AND name are equal ("group/name" in the field package).
    Affected: introduced <= our version < fixed. If fixed is null, there is no repair yet.
    Order: today, this month, note. Within a group: highest cvss first.
    """
    result = []
    for v in vulnerabilities:
        for c in sbom["components"]:
            if c["name"] in v["package"] and v["cvss"] >= 7:
                result.append({"id": v["id"], "package": v["package"], "when": "today", "reason": v["summary"]})
    return result


if __name__ == "__main__":
    data = Path(__file__).parent.parent / "data"
    sbom, vulnerabilities, decisions = (json.loads((data / f"{n}.json").read_text()) for n in ("sbom", "vulnerabilities", "decisions"))
    for r in triage(sbom, vulnerabilities, decisions, date.today()):
        print(f"{r['when']:<11}{r['id']}  {r['package']:<32}{r['reason']}")
