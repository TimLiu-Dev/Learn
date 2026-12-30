"""How sure is a result? Standard library only. You need these functions again in Project 1."""
import math
import random  # for bootstrap_difference: random.Random(seed).choices(list, k=len(list))


def wilson(passed, n, z=1.96):
    """95% interval for a pass rate: (low, high)."""
    raise NotImplementedError("wilson")


def sign_test(better, worse):
    """How often would two equally good models differ at least this much? (p-value, two sides, exact)

    better, worse: number of cases that only one of the two models solved.
    """
    raise NotImplementedError("sign_test")


def bootstrap_difference(a, b, rounds=4000, seed=1):
    """95% interval for mean(a) - mean(b). a[i] and b[i] belong to the same case."""
    raise NotImplementedError("bootstrap_difference")


def compare_labels(mine, judge):
    """Compare two lists of True (good answer) and False (bad answer).

    agreement      part of all answers with the same label
    accepts_good   part of my good answers that the judge accepts
    catches_bad    part of my bad answers that the judge rejects
    kappa          agreement beyond chance: 1 = always the same, 0 = like guessing

    A value that cannot be calculated is None: no bad answers, or chance = 1.
    """
    raise NotImplementedError("compare_labels")
