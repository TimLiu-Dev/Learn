"""Check a skill folder against the rules of agentskills.io. No packages needed.

    python3.11 practice/30-mcp-and-skills/check_skill.py practice/30-mcp-and-skills/skills/decision-note
"""
import re
import sys
from pathlib import Path

folder = Path(sys.argv[1]).resolve()
text = (folder / "SKILL.md").read_text()
head = re.match(r"---\n(.*?)\n---\n(.*)", text, re.S)
if not head:
    sys.exit("✗ SKILL.md must start with a block between two lines of ---")
fields = dict(re.findall(r"^([a-z-]+): *(.*)$", head[1], re.M))
name, description, body = fields.get("name", ""), fields.get("description", ""), head[2]
checks = {
    "name: small letters, digits, single hyphens, at most 64 characters": bool(re.fullmatch(r"[a-z0-9]+(-[a-z0-9]+)*", name)) and len(name) <= 64,
    "name is equal to the folder name": name == folder.name,
    "description: 1 to 1024 characters": 0 < len(description) <= 1024,
    'description says when to use the skill ("Use when ...")': "use when" in description.lower(),
    "SKILL.md is finished (no TODO) and has fewer than 500 lines": "TODO" not in body and len(text.splitlines()) < 500,
    "every script in scripts/ is named in SKILL.md": all(f.name in body for f in (folder / "scripts").glob("*")),
}
for sentence, ok in checks.items():
    print("✓" if ok else "✗", sentence)
sys.exit(not all(checks.values()))
