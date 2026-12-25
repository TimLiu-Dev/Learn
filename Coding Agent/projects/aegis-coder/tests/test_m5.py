import random

import pytest

from candidates import Candidate, best_of, choose, expect


def test_stops_after_the_first_good_one():
    calls = []
    chosen, made = best_of(lambda n: calls.append(n) or Candidate(n, n == 2, 5, 100), limit=5)
    assert calls == [1, 2] and chosen.number == 2 and len(made) == 2


def test_nothing_good_gives_none():
    chosen, made = best_of(lambda n: Candidate(n, False, 1, 100), limit=3)
    assert chosen is None and len(made) == 3


def test_a_crash_is_a_failed_attempt():
    def attempt(n):
        if n == 1:
            raise RuntimeError("the server is away")
        return Candidate(n, True, 1, 100)

    chosen, made = best_of(attempt)
    assert chosen.number == 2 and (made[0].number, made[0].passed, made[0].tokens) == (1, False, 0)


def test_ctrl_c_is_not_swallowed():
    def attempt(n):
        raise KeyboardInterrupt

    with pytest.raises(KeyboardInterrupt):
        best_of(attempt)


def test_choose():
    many = [Candidate(1, True, 40, 0), Candidate(2, False, 1, 0), Candidate(3, True, 6, 0), Candidate(4, True, 6, 0)]
    assert choose(many).number == 3 and choose(many[1:2]) is None and choose([]) is None


def test_expect_with_a_perfect_verifier():
    result = expect(0.5, 3)
    assert result == pytest.approx({"right": 0.875, "wrong": 0, "attempts": 1.75})
    assert expect(0, 3) == {"right": 0, "wrong": 0, "attempts": 3}


def test_expect_agrees_with_a_simulation():
    dice, right, wrong, attempts = random.Random(1), 0, 0, 0
    for _ in range(20_000):
        for _ in range(4):
            attempts += 1
            good = dice.random() < 0.3
            if good or dice.random() < 0.2:
                right += good
                wrong += not good
                break
    result = expect(0.3, 4, accepts_wrong=0.2)
    assert (result["right"], result["wrong"], result["attempts"]) == pytest.approx((right / 20_000, wrong / 20_000, attempts / 20_000), abs=0.02)
