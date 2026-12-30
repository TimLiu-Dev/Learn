#!/usr/bin/env python3
"""Look at the models on your disk without loading or changing them.

    python3.11 audit.py                     every model in ~/.omlx/models
    python3.11 audit.py FOLDER              every model below another folder
    python3.11 audit.py --hashes FOLDER     also print the SHA-256 of each file that can run code
"""
import argparse
import hashlib
import json
import pathlib
import re

RUNS_CODE = {".py", ".bin", ".pt", ".pth", ".pkl", ".ckpt"}  # Python, and formats that can hide pickle
CHANGED = ("abliterated", "heretic", "uncensored", "distill", "merge")


def front_matter(readme):
    """The settings block at the top of a model card, as a dictionary of texts.

    It stands between two lines with ---. Keep "key: value" lines. For a list, join the items with ", ".
    """
    lines = readme.splitlines()
    if not lines or lines[0].strip() != "---":
        return {}
    result, key = {}, None
    for line in lines[1:]:
        if line.strip() == "---":
            break
        if line.lstrip().startswith("- ") and key:
            item = line.strip()[2:]
            result[key] = f"{result[key]}, {item}" if result[key] else item
        elif ":" in line and not line.startswith(" "):
            key, value = line.split(":", 1)
            result[key] = value.strip()
    return result


def files_that_can_run_code(folder):
    """Names of the files below `folder` that can run code when a program loads them, sorted."""
    return sorted(str(p.relative_to(folder)) for p in folder.rglob("*") if p.suffix.lower() in RUNS_CODE)


def warnings(name, card, code_files):
    """What a person must look at before using this model. A list of short texts."""
    found = []
    text = f"{name} {card.get('tags', '')} {card.get('base_model', '')}".lower()
    words = [word for word in CHANGED if word in text]
    if words:
        found.append("changed by someone: " + ", ".join(words))
    if card.get("license") not in ("apache-2.0", "mit"):
        found.append("read the licence: " + (card.get("license_name") or card.get("license") or "none given"))
    if code_files:
        found.append("can run code: " + ", ".join(code_files))
    if not card.get("base_model"):
        found.append("the card does not say which model it was made from")
    return found


def bits(config):
    quantization = config.get("quantization") or {}
    if "bits" not in quantization:
        return "not quantized, or not said"
    special = sum(isinstance(value, dict) for value in quantization.values())
    return f"{quantization['bits']}-bit" + (f", {special} tensors with their own setting" if special else "")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder", nargs="?", default="~/.omlx/models")
    parser.add_argument("--hashes", action="store_true")
    args = parser.parse_args()
    root = pathlib.Path(args.folder).expanduser()
    configs = sorted(root.rglob("config.json"))
    if not configs:
        raise SystemExit(f"No config.json below {root}")
    for path in configs:
        folder = path.parent
        config = json.loads(path.read_text())
        readme = folder / "README.md"
        card = front_matter(readme.read_text()) if readme.exists() else {}
        size = sum(p.stat().st_size for p in folder.glob("*.safetensors")) / 1e9
        code_files = files_that_can_run_code(folder)
        print(f"\n{folder.relative_to(root)}")
        print(f"  weights     {size:.1f} GB, {bits(config)}")
        print(f"  type        {config.get('model_type')}")
        print(f"  made from   {card.get('base_model') or '?'}")
        print(f"  licence     {card.get('license_name') or card.get('license') or '?'}")
        for warning in warnings(folder.name, card, code_files):
            print(f"  LOOK        {warning}")
        if args.hashes:
            for name in code_files:
                print(f"  {hashlib.sha256((folder / name).read_bytes()).hexdigest()}  {name}")


if __name__ == "__main__":
    main()
