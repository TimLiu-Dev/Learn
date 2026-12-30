"""python test_metrics.py            checks your metrics.py
python test_metrics.py solution   checks the solution"""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).parent / (sys.argv[1] if len(sys.argv) > 1 else "")))
import numpy as np
from metrics import lost_and_gained, mean_kl, same_first_choice

A = np.array([[2.0, 1.0, 0.0], [0.0, 3.0, 0.0]])
B = np.array([[1.0, 2.0, 0.0], [0.0, 3.0, 0.0]])


def test_no_change_means_zero():
    assert abs(mean_kl(A, A)) < 1e-9


def test_shift_changes_nothing():
    assert abs(mean_kl(A, A + 5)) < 1e-9, "adding a constant to all scores does not change the probabilities"


def test_value_by_hand():
    total = math.e**2 + math.e + 1
    expected = (math.e**2 - math.e) / total / 2  # position 1 differs, position 2 is equal
    assert abs(mean_kl(A, B) - expected) < 1e-6, f"expected {expected}, got {mean_kl(A, B)}"


def test_same_first_choice():
    assert same_first_choice(A, B) == 0.5


def test_lost_and_gained():
    assert lost_and_gained([True, True, False, True], [True, False, True, False]) == (2, 1)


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
