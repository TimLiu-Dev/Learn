"""python3.11 test_compare.py            checks your compare.py
python3.11 test_compare.py solution   checks the solution"""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).parent / (sys.argv[1] if len(sys.argv) > 1 else "")))
from compare import unfair, winner


def result(name="a", read=4000, written=200, cached=0, ok=True):
    run = {"kind": "new", "read": read, "written": written, "cached": cached, "first_token_s": 1.0, "write_speed": 50.0}
    return {"name": name, "runs": [run, run | {"kind": "again", "cached": read - 10}], "checks": {"calls a tool": ok}}


def test_fair():
    assert unfair(result(), result("b", read=4030)) == [], "4,000 and 4,030 tokens are close enough"


def test_cache_unknown():
    assert unfair(result(), result("b", cached=None)) == [], "some servers do not report the cache: that is no error"


def test_unfair():
    for other, word in ((result("b", read=3000), "prompt"), (result("b", written=80), "answer"),
                        (result("b", cached=3900), "cache"), (result("b", ok=False), "calls a tool")):
        reasons = unfair(result(), other)
        assert len(reasons) == 1 and word in reasons[0], f"expected one reason with '{word}', got {reasons}"


def test_winner():
    assert winner([50, 51, 52], [70, 71, 72], True) == "second"
    assert winner([50, 51, 52], [70, 71, 72], False) == "first"


def test_tie_when_ranges_overlap():
    assert winner([50, 60, 70], [65, 80, 90], True) == "tie"


def test_tie_when_close():
    assert winner([100, 100, 101], [102, 103, 103], True) == "tie", "3% is less than the 5% limit"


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
