"""Checks the form of your texts:  python3 check.py            (or: python3 check.py solution)"""
import re
import sys
from datetime import datetime, timezone
from pathlib import Path

folder = Path(__file__).parent / (sys.argv[1] if len(sys.argv) > 1 else "starter")
VALUES = {"AV": "NALP", "AC": "LH", "AT": "NP", "PR": "NLH", "UI": "NPA", "VC": "HLN", "VI": "HLN", "VA": "HLN", "SC": "HLN", "SI": "HLN", "SA": "HLN"}
bad = 0


def check(name, ok, help_text):
    global bad
    bad += not ok
    print("PASS" if ok else "FAIL", name + ("" if ok else f"\n     {help_text}"))


def words(text):
    return len(text.split())


def finding(file, needed):
    text = (folder / file).read_text()
    title = next((line[2:].strip() for line in text.splitlines() if line.startswith("# ")), "")
    parts = {m[1].lower(): m[2].strip() for m in re.finditer(r"^## (\w+)\n(.*?)(?=^## |\Z)", text, re.M | re.S)}
    print(f"\n{file}")
    check("title says who can do what", words(title) >= 6 and "TODO" not in title, "Six words or more, for example: Any user can ...")
    vector = re.search(r"CVSS:4\.0/(\S+)", parts.get("severity", ""))
    metrics = [m.split(":") for m in vector[1].split("/")] if vector else []
    valid = [m[0] for m in metrics] == list(VALUES) and all(len(m) == 2 and len(m[1]) == 1 and m[1] in VALUES[m[0]] for m in metrics)
    check("complete CVSS 4.0 vector", valid, "All 11 metrics in the order " + " ".join(VALUES) + ". Use the calculator from the lesson.")
    chosen = dict(m for m in metrics if len(m) == 2)
    for metric, (allowed, reason) in needed.items():
        check(f"{metric} fits the situation", chosen.get(metric, "?") in allowed, reason)
    impact = parts.get("impact", "")
    check("impact in plain words", words(impact) >= 15 and not re.search(r"confidentiality|SSRF|race condition|CWE|compromise", impact, re.I),
          "At least 15 words, and no security terms. Your reader is a manager.")
    check("steps can be repeated", len(re.findall(r"^\d+\. \S+", parts.get("steps", ""), re.M)) >= 3 and "expected" in parts.get("steps", "").lower(),
          "Three numbered steps or more, and one sentence that begins with 'Expected:'")
    check("cause names the file", ".kt" in parts.get("cause", ""), "Which file, and which function?")
    check("fix and retest are concrete", words(parts.get("fix", "")) >= 12 and words(parts.get("retest", "")) >= 12,
          "At least 12 words each. What must be refused afterwards, and what must still work?")


finding("finding-voucher.md", {
    "AT": ("P", "The requests must arrive at the same moment. The situation must fit."),
    "PR": ("L", "The user needs a normal account."),
    "VC": ("N", "Nothing can be read."),
})
finding("finding-preview.md", {
    "UI": ("N", "No victim takes part."),
    "SC": ("HL", "The damage is not only in the preview itself, but in systems behind it."),
})

print("\nsecurity.txt")
fields = [line.split(":", 1) for line in (folder / "security.txt").read_text().splitlines() if ":" in line]
contact = [v.strip() for k, v in fields if k.strip().lower() == "contact"]
check("contact is an address that can be opened", bool(contact) and all(re.match(r"(mailto:|https://|tel:)\S+", c) for c in contact),
      "Each contact begins with mailto:, https:// or tel:")
expires = [v.strip() for k, v in fields if k.strip().lower() == "expires"]
try:
    days = (datetime.fromisoformat(expires[0].replace("Z", "+00:00")) - datetime.now(timezone.utc)).days if len(expires) == 1 else -1
except (ValueError, TypeError):
    days = -1
check("expires once, within a year", 0 <= days <= 366, "RFC 9116 demands exactly one date, such as 2027-12-01T00:00:00Z, and recommends less than a year.")

print("\nreply.md")
reply = (folder / "reply.md").read_text()
check("thanks the reporter", "thank" in reply.lower(), "Somebody did unpaid work for you.")
check("says what happens next, and when", bool(re.search(r"\b(by|on|within|until)\s+(\w+day|\d|the end)", reply, re.I)), "Name a day.")
check("is short and complete", 40 <= words(reply) <= 160 and "TODO" not in reply, "Between 40 and 160 words.")

print("\nThe form is good. Now use the questions in the README." if not bad else f"\n{bad} to go.")
sys.exit(1 if bad else 0)
