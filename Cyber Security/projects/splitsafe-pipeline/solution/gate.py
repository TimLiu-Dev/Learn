"""The gate: reads the results of all scanners, and decides whether a change may be merged.

python3 solution/gate.py results            exit code 0: go, 1: blocked, 2: the gate itself could not do its work

Rules of the team
 1. A result file of every scanner in EXPECTED must exist and be readable. Otherwise exit code 2.
 2. critical and high block. medium and low are only shown. Secrets always block, whatever their level.
 3. triage.json can silence a finding, by its id. Each entry needs: id, decision, reason, owner.
    decision is "false_positive", or "accepted". "accepted" also needs "until" (a date, at most 180 days from today).
    A secret can never be "accepted". An entry that breaks a rule has no effect, and is reported as a problem.
 4. After the date in "until", the finding counts again.
 5. The id stays the same when the code only moves to another line. Exception: secrets, where the line belongs to the id,
    because gitleaks hides the text. Otherwise a second key in the same file would be silent, too.
"""
import hashlib
import json
import os
import sys
from datetime import date, timedelta
from pathlib import Path

EXPECTED = ("semgrep", "osv-scanner", "gitleaks")


class GateError(Exception):
    """The gate cannot decide. This must never look like a green result."""


def severity(result, rule):
    """critical, high, medium or low. GitHub's limits for security-severity: from 9.0, from 7.0, from 4.0, below.
    Without this number: error is high, warning is medium, everything else is low."""
    number = (rule.get("properties") or {}).get("security-severity") or (result.get("properties") or {}).get("security-severity")
    if number is not None:
        score = float(number)
        return "critical" if score >= 9 else "high" if score >= 7 else "medium" if score >= 4 else "low"
    level = result.get("level") or rule.get("defaultConfiguration", {}).get("level") or "warning"
    return {"error": "high", "warning": "medium"}.get(level, "low")


def finding_id(tool, rule, file, line, text):
    """12 characters that name a finding"""
    place = line if tool == "gitleaks" else text
    return hashlib.sha256(f"{tool}|{rule}|{file}|{place}".encode()).hexdigest()[:12]


def load(folder):
    """All findings: [{id, tool, rule, file, line, severity, message}]"""
    findings = {}
    for tool in EXPECTED:
        path = Path(folder) / f"{tool}.sarif"
        try:
            runs = json.loads(path.read_text())["runs"]
        except (OSError, ValueError, KeyError, TypeError) as error:
            raise GateError(f"no usable result of {tool} ({type(error).__name__})") from error
        if not runs:
            raise GateError(f"{tool} did not run")
        for run in runs:
            rules = {r["id"]: r for r in run["tool"]["driver"].get("rules", [])}
            for result in run.get("results") or []:
                place = result["locations"][0]["physicalLocation"]
                region = place.get("region", {})
                file, line = place["artifactLocation"]["uri"], region.get("startLine", 0)
                message = " ".join(result["message"]["text"].split())
                rule = result["ruleId"].split(".")[-1]
                text = region.get("snippet", {}).get("text", "").strip() or message
                key = finding_id(tool, rule, file, line, text)
                findings[key] = {"id": key, "tool": tool, "rule": rule, "file": file, "line": line,
                                 "severity": severity(result, rules.get(result["ruleId"], {})), "message": message}
    return sorted(findings.values(), key=lambda f: (["critical", "high", "medium", "low"].index(f["severity"]), f["tool"], f["file"], f["line"]))


def decide(findings, triage, today):
    """{"block": [findings], "show": [findings], "silent": [findings], "problems": [texts]}"""
    by_id = {f["id"]: f for f in findings}
    valid, problems = set(), []
    for entry in triage:
        problem = check_entry(entry, by_id.get(entry.get("id")), today)
        if problem:
            problems.append(f"triage.json, {entry.get('id', 'entry without id')}: {problem}")
        else:
            valid.add(entry["id"])

    result = {"block": [], "show": [], "silent": [], "problems": problems}
    for f in findings:
        blocks = f["severity"] in ("critical", "high") or f["tool"] == "gitleaks"
        result["silent" if f["id"] in valid else "block" if blocks else "show"].append(f)
    return result


def check_entry(entry, finding, today):
    """None if the entry may silence its finding, otherwise the reason why not"""
    if finding is None:
        return "nothing has this id any more. Delete the entry"
    if not all(str(entry.get(field) or "").strip() for field in ("reason", "owner")):
        return "reason and owner are missing"
    if entry.get("decision") == "false_positive":
        return None
    if entry.get("decision") != "accepted":
        return "decision must be false_positive or accepted"
    if finding["tool"] == "gitleaks":
        return "a secret cannot be accepted. Replace it"
    try:
        until = date.fromisoformat(entry.get("until") or "")
    except (TypeError, ValueError):
        return "accepted needs a date in until"
    if until < today:
        return f"accepted only until {until}. Decide again"
    if until > today + timedelta(days=180):
        return "until is more than 180 days away"
    return None


def cell(value):
    """Foreign text inside a Markdown table"""
    text = " ".join(str(value).split())
    for sign, safe in (("&", "&amp;"), ("<", "&lt;"), (">", "&gt;"), ("|", "&#124;"), ("[", "&#91;"), ("]", "&#93;"), ("`", "&#96;")):
        text = text.replace(sign, safe)
    return text[:200]


def summary(decision):
    """Markdown for people. Texts of scanners can contain foreign text, so no HTML, no new table cells."""
    rows = ["# Security gate: " + ("BLOCKED" if decision["block"] else "ok"), ""]
    for name, title in (("block", "Repair before the merge"), ("show", "Good to know")):
        if decision[name]:
            rows += [f"## {title} ({len(decision[name])})", "", "| Level | Where | What | id |", "|---|---|---|---|"]
            rows += [f"| {f['severity']} | {cell(f['file'])}:{f['line']} | {cell(f['rule'])}: {cell(f['message'])} | {f['id']} |" for f in decision[name]]
            rows.append("")
    rows += [f"- Problem: {cell(p)}" for p in decision["problems"]]
    rows.append(f"\n{len(decision['silent'])} findings are silent because of triage.json.")
    return "\n".join(rows)


def main(folder, triage_file, today):
    try:
        decision = decide(load(folder), json.loads(Path(triage_file).read_text()), today)
    except (GateError, OSError, ValueError) as error:
        print("The gate could not decide:", error)
        return 2
    text = summary(decision)
    print(text)
    if "GITHUB_STEP_SUMMARY" in os.environ:
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as f:
            f.write(text + "\n")
    return 1 if decision["block"] else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "results", Path(__file__).parent / "triage.json", date.today()))
