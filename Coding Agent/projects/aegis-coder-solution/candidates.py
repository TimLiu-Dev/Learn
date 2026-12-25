"""Milestone 5: several attempts, and a check that chooses."""

from collections.abc import Callable
from dataclasses import dataclass


@dataclass
class Candidate:
    number: int
    passed: bool  # the verifier accepted it
    size: int  # changed lines
    tokens: int
    value: object = None  # for example the folder


def best_of(attempt: Callable[[int], Candidate], limit: int = 3) -> tuple[Candidate | None, list[Candidate]]:
    """Call attempt(1), attempt(2), ... at most limit times. Stop after the first one that passed.

    Return (the chosen one, all candidates). None if no candidate passed: never return "the best of the bad ones".
    An attempt that raises an exception counts as a failed candidate with its number, size 0 and tokens 0. KeyboardInterrupt goes through.
    """
    # >>> your part: best_of
    made = []
    for number in range(1, limit + 1):
        try:
            made.append(attempt(number))
        except Exception as error:
            made.append(Candidate(number, False, 0, 0, error))
        if made[-1].passed:
            return made[-1], made
    return None, made
    # <<< end


def choose(candidates: list[Candidate]) -> Candidate | None:
    """For attempts that ran at the same time: the candidate with the fewest changed lines among those that passed.
    Equal: the lower number. None if nothing passed."""
    # >>> your part: choose
    return min((c for c in candidates if c.passed), key=lambda c: (c.size, c.number), default=None)
    # <<< end


def expect(p: float, limit: int, accepts_wrong: float = 0.0) -> dict[str, float]:
    """What best_of can bring, if the attempts are independent and each is right with probability p.

    accepts_wrong: how often the verifier accepts a wrong candidate. It accepts every right one.
    With a = p + (1 - p) * accepts_wrong, the chance that one attempt is accepted:
    "right":    a right one was chosen: p/a * (1 - (1-a)**limit)
    "wrong":    a wrong one was chosen. This is the dangerous case, because it looks finished
    "attempts": expected number of attempts: (1 - (1-a)**limit) / a
    a = 0 gives 0, 0 and limit.
    """
    # >>> your part: expect
    a = p + (1 - p) * accepts_wrong
    if a == 0:
        return {"right": 0.0, "wrong": 0.0, "attempts": float(limit)}
    accepted = 1 - (1 - a) ** limit
    return {"right": p / a * accepted, "wrong": (1 - p / a) * accepted, "attempts": accepted / a}
    # <<< end
