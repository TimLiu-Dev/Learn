"""How sure is a result? The functions from Lesson 20."""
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
