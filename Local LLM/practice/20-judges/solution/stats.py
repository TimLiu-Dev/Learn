"""How sure is a result? Standard library only. You need these functions again in Project 1."""
import math
import random


def wilson(passed, n, z=1.96):
    """95% interval for a pass rate: (low, high)."""
    if n == 0:
        return 0.0, 1.0
    p = passed / n
    middle = (p + z * z / (2 * n)) / (1 + z * z / n)
    half = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / (1 + z * z / n)
    return max(0.0, middle - half), min(1.0, middle + half)


def sign_test(better, worse):
    """How often would two equally good models differ at least this much? (p-value, two sides, exact)

    better, worse: number of cases that only one of the two models solved.
    """
    n = better + worse
    if n == 0:
        return 1.0
    tail = sum(math.comb(n, k) for k in range(max(better, worse), n + 1)) / 2**n
    return min(1.0, 2 * tail)


def bootstrap_difference(a, b, rounds=4000, seed=1):
    """95% interval for mean(a) - mean(b). a[i] and b[i] belong to the same case."""
    differences = [x - y for x, y in zip(a, b, strict=True)]
    rng = random.Random(seed)
    means = sorted(sum(rng.choices(differences, k=len(differences))) / len(differences) for _ in range(rounds))
    return means[int(rounds * 0.025)], means[int(rounds * 0.975) - 1]


def compare_labels(mine, judge):
    """Compare two lists of True (good answer) and False (bad answer).

    agreement      part of all answers with the same label
    accepts_good   part of my good answers that the judge accepts
    catches_bad    part of my bad answers that the judge rejects
    kappa          agreement beyond chance: 1 = always the same, 0 = like guessing

    A value that cannot be calculated is None: no bad answers, or chance = 1.
    """
    pairs = list(zip(mine, judge, strict=True))
    n = len(pairs)
    good = [j for m, j in pairs if m]
    bad = [j for m, j in pairs if not m]
    agreement = sum(m == j for m, j in pairs) / n
    mine_good, judge_good = len(good) / n, sum(judge) / n
    chance = mine_good * judge_good + (1 - mine_good) * (1 - judge_good)
    return {
        "agreement": agreement,
        "accepts_good": sum(good) / len(good) if good else None,
        "catches_bad": sum(not j for j in bad) / len(bad) if bad else None,
        "kappa": (agreement - chance) / (1 - chance) if chance < 1 else None,
    }
