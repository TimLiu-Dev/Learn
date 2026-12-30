"""Three numbers for one ranked list. `right` is a list of True and False, best result first."""
import math


def recall_at(right, k, total=1):
    """Which part of the right passages is among the first k?"""
    return min(sum(right[:k]), total) / total


def reciprocal_rank(right):
    """1 for the first place, 1/2 for the second, 0 if nothing is right. The mean over all questions is MRR."""
    return next((1 / place for place, ok in enumerate(right, 1) if ok), 0.0)


def ndcg_at(right, k, total=1):
    """Every right result counts, and less the lower it stands. 1 means: all right passages at the top."""
    gain = sum(ok / math.log2(place + 1) for place, ok in enumerate(right[:k], 1))
    best = sum(1 / math.log2(place + 1) for place in range(1, min(total, k) + 1))
    return gain / best
