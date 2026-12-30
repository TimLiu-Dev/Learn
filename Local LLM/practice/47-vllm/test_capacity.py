"""python -m pytest -q practice/47-vllm            (SOLUTION=1 in front for the solution)"""
import os
import sys
from pathlib import Path

import pytest

here = Path(__file__).parent
sys.path.insert(0, str(here / "solution" if os.environ.get("SOLUTION") else here))
import capacity as c  # noqa: E402


def level(rate, good, bad=0, failed=0, unfinished=0):
    return {"rate": rate, "done": [(200, 20)] * good + [(3000, 20)] * bad, "failed": failed, "unfinished": unfinished, "tokens_per_second": 100}


def test_both_promises_count():
    one = {"rate": 1, "done": [(200, 20), (200, 80), (2000, 20), (1000, 50)], "failed": 0, "unfinished": 0}
    assert c.good_share(one, 1000, 50) == 0.5


def test_failed_requests_are_bad():
    assert c.good_share(level(1, good=8, failed=2), 1000, 50) == 0.8


def test_a_few_unfinished_requests_are_normal():
    assert c.good_share(level(1, good=90, unfinished=10), 1000, 50) == 1


def test_many_unfinished_requests_are_bad():
    assert c.good_share(level(8, good=34, unfinished=70), 1000, 50) == pytest.approx(34 / 104)


def test_capacity_stops_at_the_first_bad_level():
    levels = [level(1, 100), level(2, 98, 2), level(4, 80, 20), level(6, 100)]
    assert c.capacity(levels, 1000, 50) == 2, "a good result above a bad one is luck, not capacity"
    assert c.capacity(levels[2:], 1000, 50) == 0


def test_price():
    assert c.dollars_per_million(3.6, 1000) == pytest.approx(1.0)
