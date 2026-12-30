"""python -m pytest -q practice/50-drills            (SOLUTION=1 in front for the solution)"""
import os
import sys
from pathlib import Path

import pytest

here = Path(__file__).parent
sys.path.insert(0, str(here / "solution" if os.environ.get("SOLUTION") else here))
from guards import Breaker  # noqa: E402


@pytest.fixture
def clock():
    class Clock:
        now = 0.0

        def __call__(self):
            return self.now
    return Clock()


def fail(breaker, times):
    for _ in range(times):
        assert breaker.allow()
        breaker.failure()


def test_opens_after_three_failures(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 3)
    assert not breaker.allow()


def test_a_success_starts_the_count_again(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 2)
    breaker.success()
    fail(breaker, 2)
    assert breaker.allow(), "2 failures, a success, 2 failures: never three in a row"


def test_one_request_tries_after_the_rest(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 3)
    clock.now = 10
    assert [breaker.allow() for _ in range(3)] == [True, False, False]


def test_good_trial_closes(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 3)
    clock.now = 10
    breaker.allow()
    breaker.success()
    assert breaker.allow() and breaker.allow()


def test_bad_trial_opens_again(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 3)
    clock.now = 10
    fail(breaker, 1)
    clock.now = 19
    assert not breaker.allow(), "one failed trial is enough for a new rest"
    clock.now = 20
    assert breaker.allow()


def test_a_trial_without_result_lets_the_next_one_try(clock):
    breaker = Breaker(3, 10, clock)
    fail(breaker, 3)
    clock.now = 10
    breaker.allow()
    breaker.no_result()
    assert breaker.allow()
