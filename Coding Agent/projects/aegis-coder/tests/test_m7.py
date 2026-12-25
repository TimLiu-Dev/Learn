import pytest

from report import compare, sign_test


def test_sign_test():
    assert sign_test(0, 0) == 1 and sign_test(1, 1) == 1
    assert sign_test(5, 0) == pytest.approx(0.0625) and sign_test(8, 1) == pytest.approx(0.0390625)


def rows(**solved):
    return [{"task": t, "solved": bool(s), "tokens": 10, "seconds": 1} for t, trials in solved.items() for s in trials]


def test_compare_is_paired_by_task():
    result = compare(rows(a=[1, 0], b=[1, 1], c=[0, 0], only_old=[1]), rows(a=[1, 1], b=[0, 1], c=[0, 0]))
    assert (result["tasks"], result["better"], result["worse"], result["p"]) == (3, ["a"], ["b"], 1.0)
