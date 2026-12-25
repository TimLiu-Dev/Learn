"""Looks for gaps in your threat model:  python3 check.py            (or: python3 check.py solution/threat-model.md)"""
import re
import sys
from pathlib import Path

here = Path(__file__).parent
path = Path(sys.argv[1]) if len(sys.argv) > 1 else here / "starter/threat-model.md"
text = path.read_text()
LETTERS = ["Spoofing", "Tampering", "Repudiation", "Information disclosure", "Denial of service", "Elevation of privilege"]
gaps = []


def rows(first_cell):
    """All table rows whose first cell matches the pattern."""
    cells = [[c.strip() for c in line.strip().strip("|").split("|")] for line in text.splitlines() if line.startswith("|")]
    return [r for r in cells if re.fullmatch(first_cell, r[0])]


flows = {r[0]: r for r in rows(r"\d+") if len(r) == 5}
threats = [r for r in rows(r"T\d+")]
if len(flows) < 5:
    gaps.append(f"You describe {len(flows)} flows. Login, receipts with photos and settle up need at least 5.")
if len(threats) < 8:
    gaps.append(f"You have {len(threats)} threats. Aim for at least 8.")
for t in threats:
    if len(t) != 8:
        gaps.append(f"{t[0]}: the row has {len(t)} cells and needs 8.")
        continue
    name, flow, letter, threat, risk, answer, action, how = t
    if flow not in flows:
        gaps.append(f"{name}: flow {flow} is not in your list of flows.")
    if letter not in LETTERS:
        gaps.append(f"{name}: '{letter}' is not a STRIDE name.")
    if len(threat.split()) < 7:
        gaps.append(f"{name}: say who does what, and what happens then.")
    if risk not in ("high", "medium", "low") or answer not in ("remove", "reduce", "move", "accept"):
        gaps.append(f"{name}: risk is high, medium or low. Answer is remove, reduce, move or accept.")
    if len(action.split()) < 4 or len(how.split()) < 4:
        gaps.append(f"{name}: action and check must be concrete.")
    if answer == "accept" and (risk == "high" or not re.search(rf"^- {name}\b.*accepted by", text, re.M | re.I)):
        gaps.append(f"{name}: an accepted risk is not high, and stands in the list with 'accepted by'.")
complete = [t for t in threats if len(t) == 8]
unseen = [f for f, r in flows.items() if r[4].lower().startswith("yes") and f not in {t[1] for t in complete}]
if unseen:
    gaps.append(f"These flows cross a boundary but have no threat: {', '.join(unseen)}")
missing = [x for x in LETTERS if x not in {t[2] for t in complete}]
if missing:
    gaps.append(f"No threat for: {', '.join(missing)}. Did you ask these questions?")
if re.search(r"^- \.\.\.$|^\(", text, re.M):
    gaps.append("Some parts of the template are still empty.")

print("\n".join("GAP  " + g for g in gaps) if gaps else "No gaps found. A script cannot tell whether the model is wise: ask a person or your AI teacher what you missed.")
sys.exit(1 if gaps else 0)
