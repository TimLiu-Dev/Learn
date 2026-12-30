"""python test_my_tools.py             checks your code
python test_my_tools.py solution    checks the answer"""
import sys
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
import my_tools  # noqa: E402

ROWS = [{"request": f"r{i}", "command": "NONE", "template": f"t{i % 20}"} for i in range(200)]
SHARES = {"train": 0.8, "valid": 0.1, "test": 0.1}


def test_no_template_in_two_parts():
    parts = my_tools.split_by_template(ROWS, SHARES)
    seen = [{row["template"] for row in part} for part in parts.values()]
    assert not (seen[0] & seen[1] or seen[0] & seen[2] or seen[1] & seen[2]), "one template is in two parts: leakage"


def test_every_row_is_used_once():
    parts = my_tools.split_by_template(ROWS, SHARES)
    assert sorted(row["request"] for part in parts.values() for row in part) == sorted(row["request"] for row in ROWS)
    assert all(parts[name] for name in SHARES), "a part is empty"


def test_split_is_the_same_every_time():
    assert my_tools.split_by_template(ROWS, SHARES, seed=3) == my_tools.split_by_template(ROWS, SHARES, seed=3)


def test_chat_format():
    got = my_tools.to_chat({"request": "call Tom", "command": "CALL Tom", "template": "x"}, "Do it.")
    assert [m["role"] for m in got["messages"]] == ["system", "user", "assistant"], got
    assert [m["content"] for m in got["messages"]] == ["Do it.", "call Tom", "CALL Tom"], got
    assert set(got) == {"messages"}, "only the messages belong in the training file"


def test_wilson():
    low, high = my_tools.wilson(80, 100)
    assert abs(low - 0.711) < 0.002 and abs(high - 0.867) < 0.002, (low, high)


def test_compare():
    assert my_tools.compare([True, False, False, True], [True, True, True, False]) == (2, 1)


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
