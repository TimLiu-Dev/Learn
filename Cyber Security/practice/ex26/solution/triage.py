"""Turns an SBOM, a list of vulnerabilities and earlier decisions into a plan."""
import json
from datetime import date
from pathlib import Path

ORDER = ["today", "this month", "note"]


def version(text):
    numbers = [int(part) for part in text.split(".")]
    return tuple(numbers + [0] * (4 - len(numbers)))   # 3.0 and 3.0.0 are the same


def affects(v, own):
    return version(v["introduced"]) <= version(own) and (v["fixed"] is None or version(own) < version(v["fixed"]))


def triage(sbom, vulnerabilities, decisions, today):
    components = {f"{c['group']}/{c['name']}": c for c in sbom["components"]}
    valid = {d["id"]: d for d in decisions if d["status"] == "not_affected" and date.fromisoformat(d["expires"]) >= today}

    result = []
    for v in sorted(vulnerabilities, key=lambda v: -v["cvss"]):
        component = components.get(v["package"])
        if component is None or not affects(v, component["version"]):
            continue
        if component.get("scope") == "excluded":
            when, reason = "note", "only in tests"
        elif v["id"] in valid:
            when, reason = "note", valid[v["id"]]["note"]
        elif v["kev"]:
            when, reason = "today", "already used by attackers (KEV)"
        elif v["epss"] >= 0.5:
            when, reason = "today", f"probably used soon (EPSS {v['epss']})"
        else:
            when, reason = "this month", f"CVSS {v['cvss']}"
        action = f"update to {v['fixed']}" if v["fixed"] else "no repair yet, reduce the risk"
        result.append({"id": v["id"], "package": v["package"], "when": when, "reason": reason if when == "note" else f"{reason}, {action}"})
    return sorted(result, key=lambda r: ORDER.index(r["when"]))   # stable: the order by cvss stays


if __name__ == "__main__":
    data = Path(__file__).parent.parent / "data"
    sbom, vulnerabilities, decisions = (json.loads((data / f"{n}.json").read_text()) for n in ("sbom", "vulnerabilities", "decisions"))
    for r in triage(sbom, vulnerabilities, decisions, date.today()):
        print(f"{r['when']:<11}{r['id']}  {r['package']:<32}{r['reason']}")
