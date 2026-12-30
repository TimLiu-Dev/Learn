"""The answer."""
import json
import re
from pathlib import Path

NEEDED = ["license", "base_model", "base_model_revision", "language"]
ALLOWED = {"config.json", "generation_config.json", "tokenizer.json", "tokenizer_config.json", "chat_template.jinja",
           "model.safetensors.index.json", "README.md", "LICENSE"}


def front_matter(text):
    lines = text.splitlines()
    if not lines or lines[0].strip() != "---" or "---" not in lines[1:]:
        return {}
    pairs = {}
    for line in lines[1:lines.index("---", 1)]:
        key, colon, value = line.partition(":")
        if colon and not line.startswith((" ", "-")):
            pairs[key.strip()] = value.strip()
    return pairs


def score_rows(text):
    rows = re.findall(r"^\|\s*([\w.-]+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|", text, re.M)
    return {name: (int(right), int(total)) for name, right, total in rows}


def problems(folder, results):
    folder, results, found = Path(folder), Path(results), []
    text = (folder / "README.md").read_text() if (folder / "README.md").exists() else ""
    facts = front_matter(text)
    found += [f"README.md: {key} is missing" for key in NEEDED if not facts.get(key)]
    if not re.fullmatch(r"[0-9a-f]{40}", facts.get("base_model_revision", "")):
        found.append("base_model_revision is not a full commit id")
    scores = score_rows(text)
    if not scores:
        found.append("README.md has no score row")
    for name, claimed in scores.items():
        file = results / f"{name}.jsonl"
        if not file.exists():
            found.append(f"{name}: no results file, so nobody can check this number")
            continue
        right = [json.loads(line)["right"] for line in file.read_text().splitlines()]
        if claimed != (sum(right), len(right)):
            found.append(f"{name}: the card says {claimed[0]} of {claimed[1]}, the results say {sum(right)} of {len(right)}")
    for file in sorted(folder.iterdir()):
        if file.name not in ALLOWED and file.suffix not in (".safetensors", ".gguf"):
            found.append(f"{file.name} does not belong in a public model folder")
    return found
