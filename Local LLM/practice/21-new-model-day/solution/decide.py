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
    checks = [
        (model["licence_ok"], "the licence does not allow my use"),
        (model["gb"] <= rule["max_gb"], f"{model['gb']} GB is too big"),
        (model["smoke_ok"], "the smoke test failed"),
        (model["speed"] >= rule["min_speed"], f"{model['speed']} tokens/s is too slow"),
        (model["ttft"] <= rule["max_ttft"], f"{model['ttft']} s until the first token is too long"),
        (not model["must_failed"], f"important cases failed: {model['must_failed']}"),
    ]
    return [reason for ok, reason in checks if not ok]


def decide(rule, old, new, better, worse):
    """("replace" or "keep" or "test more", reason). better, worse: cases that only the new or only the old model solved."""
    problems = hard_limits(rule, new)
    if problems:
        return "keep", "; ".join(problems)
    if sign_test(better, worse) < 0.05:
        return ("replace", "clearly better") if better > worse else ("keep", "the new model is clearly worse")
    if better - worse >= rule["promising"]:
        return "test more", f"{better} to {worse} is promising, but it can be luck"
    if better >= worse and new["speed"] >= rule["much_faster"] * old["speed"]:
        return "replace", "no clear difference in quality, but much faster"
    return "keep", "no clear reason to change"
