"""python test_my_rewards.py             checks your code
python test_my_rewards.py solution    checks the answer"""
import sys
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
from my_rewards import correct_reward, make_pair  # noqa: E402

THINK = "<think>\n\n</think>\n\n"


def test_pair():
    got = make_pair("Do it.", "wake me at 7", "ALARM 07:00 TODAY", THINK + "ALARM 19:00 TODAY")
    assert got == {"system": "Do it.", "prompt": "wake me at 7", "chosen": "ALARM 07:00 TODAY", "rejected": "ALARM 19:00 TODAY"}, got


def test_no_pair_for_a_right_answer():
    assert make_pair("Do it.", "call Tom", "CALL Tom", THINK + "CALL Tom") is None


def test_right_answer_gets_one():
    assert correct_reward(THINK + "TIMER 20", "TIMER 20") == 1.0


def test_wrong_kind_gets_nothing():
    assert correct_reward("NONE", "TIMER 20") == 0.0
    assert correct_reward("Sure, I set the timer to 20 minutes", "TIMER 20") == 0.0


def test_partly_right_gets_less_than_half():
    got = correct_reward("ALARM 19:00 TODAY", "ALARM 07:00 TODAY")
    assert 0.3 < got < 0.34, f"two of three words are right: expected 0.33, got {got}"


def test_extra_words_do_not_help():
    assert correct_reward("CALL Tom Tom Tom Tom", "CALL Tom") < correct_reward("CALL Tim", "CALL Tom") + 0.01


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
