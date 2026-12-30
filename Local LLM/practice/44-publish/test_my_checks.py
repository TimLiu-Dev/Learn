"""python test_my_checks.py             checks your code
python test_my_checks.py solution    checks the answer"""
import json
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
from my_checks import front_matter, problems, score_rows  # noqa: E402

CARD = """---
license: apache-2.0
base_model: Qwen/Qwen3-0.6B
base_model_revision: c1899de289a04d12100db370d81485cdf75e47ca
language: en
tags:
- lora
---
# My model

| Run | Right | Cases |
|---|---|---|
| tuned | 2 | 3 |
"""


def build(card, files=("config.json", "model.safetensors")):
    root = Path(tempfile.mkdtemp())
    (root / "model").mkdir()
    (root / "results").mkdir()
    (root / "model" / "README.md").write_text(card)
    for name in files:
        (root / "model" / name).write_text("")
    (root / "results" / "tuned.jsonl").write_text("".join(json.dumps({"right": r}) + "\n" for r in (True, True, False)))
    return problems(root / "model", root / "results")


def test_front_matter():
    got = front_matter(CARD)
    assert got.get("license") == "apache-2.0" and got.get("base_model") == "Qwen/Qwen3-0.6B", got
    assert front_matter("# No front matter") == {}


def test_score_rows():
    assert score_rows(CARD) == {"tuned": (2, 3)}, score_rows(CARD)


def test_a_good_folder_has_no_problems():
    assert build(CARD) == [], build(CARD)


def test_missing_license():
    assert len(build(CARD.replace("license: apache-2.0\n", ""))) == 1


def test_a_branch_name_is_not_a_revision():
    assert len(build(CARD.replace("c1899de289a04d12100db370d81485cdf75e47ca", "main"))) == 1


def test_a_better_number_in_the_card_is_found():
    assert len(build(CARD.replace("| 2 | 3 |", "| 3 | 3 |"))) == 1


def test_a_number_without_results_is_found():
    assert len(build(CARD.replace("| tuned |", "| best-run |"))) == 1


def test_private_files_are_found():
    assert len(build(CARD, ("model.safetensors", "train.jsonl", ".env"))) == 2


failed = 0
for name, check in list(globals().items()):
    if name.startswith("test_"):
        try:
            check()
            print("ok    ", name)
        except Exception as error:
            failed += 1
            print("FAILED", name, "-", type(error).__name__, error)
sys.exit(1 if failed else 0)
