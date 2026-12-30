"""python3.11 test_audit.py            checks your audit.py
python3.11 test_audit.py solution   checks the solution"""
import pathlib
import sys
import tempfile

sys.path.insert(0, str(pathlib.Path(__file__).parent / (sys.argv[1] if len(sys.argv) > 1 else "")))
from audit import files_that_can_run_code, front_matter, warnings

CARD = """---
license: other
license_name: qwen-community-1.0
license_link: https://example.com/LICENSE
base_model:
- someone/Big-Model-Distill
- Qwen/Big-Model
tags:
- mlx
- mtp
---
# Title
license: this line is text, not settings
"""


def test_front_matter():
    card = front_matter(CARD)
    assert card["license_name"] == "qwen-community-1.0", card
    assert card["license_link"] == "https://example.com/LICENSE", "split only at the first colon"
    assert card["base_model"] == "someone/Big-Model-Distill, Qwen/Big-Model", card.get("base_model")
    assert card["license"] == "other", "stop at the second line with ---"


def test_card_without_settings():
    assert front_matter("# Only a title\n") == {}


def test_code_files():
    with tempfile.TemporaryDirectory() as folder:
        root = pathlib.Path(folder)
        (root / "sub").mkdir()
        for name in ("model.safetensors", "config.json", "tokenizer.py", "sub/weights.PT"):
            (root / name).write_text("x")
        assert files_that_can_run_code(root) == ["sub/weights.PT", "tokenizer.py"], files_that_can_run_code(root)


def test_clean_model():
    assert warnings("Model-8bit", {"license": "mit", "base_model": "maker/Model"}, []) == []


def test_every_warning():
    found = warnings("Model-4bit", {"license": "other", "license_name": "special-1.0", "tags": "mlx, Abliterated"}, ["a.py"])
    text = " | ".join(found)
    assert len(found) == 4, f"expected 4 warnings, got {found}"
    for part in ("abliterated", "special-1.0", "a.py"):
        assert part in text, f"{part} is missing in {found}"


if __name__ == "__main__":
    failed = 0
    for name, test in [(n, f) for n, f in globals().items() if n.startswith("test_")]:
        try:
            test()
            print("ok  ", name)
        except Exception as error:
            failed += 1
            print("FAIL", name, "-", type(error).__name__, error)
    sys.exit(failed > 0)
