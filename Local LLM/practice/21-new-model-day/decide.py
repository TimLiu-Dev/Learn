"""The decision rule. Change the numbers in RULE before you look at results, never after."""
from math import comb

RULE = {
    "max_gb": 100,        # file size that leaves room for the conversation
    "min_speed": 25,      # tokens per second
    "max_ttft": 10,       # seconds until the first token of an 8,000-token prompt
    "much_faster": 1.5,   # equally good, but this many times faster: worth a change
    "promising": 3,       # so many more cases solved, but not clear: test more
}


def sign_test(better, worse):
    n = better + worse
    return min(1.0, 2 * sum(comb(n, k) for k in range(max(better, worse), n + 1)) / 2**n) if n else 1.0


def hard_limits(rule, model):
    """Reasons to stop at once. An empty list means: go on."""
    raise NotImplementedError("copy it from the lab")


def decide(rule, old, new, better, worse):
    """("replace" or "keep" or "test more", reason). better, worse: cases that only the new or only the old model solved."""
    raise NotImplementedError("copy it from the lab")
