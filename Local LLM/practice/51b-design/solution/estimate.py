"""The answer for Lesson 51b."""
import math


def busiest_rate(users, per_day, share=0.2):
    return users * per_day * share / 3600


def inside(rate, case):
    seconds = case["ttft_s"] + case["out"] * case["tpot_ms"] / 1000
    return rate * seconds


def machines(case, gpu):
    rate = busiest_rate(case["users"], case["per_day"])
    read = rate * case["prompt"] * (1 - case["cached"])
    write = rate * case["out"]
    busy = read / gpu["read"] + write / gpu["write"]
    for_speed = busy / (2 / 3)  # a third stays free

    conversations = inside(rate, case) * case["burst"]
    cache_gb = conversations * (case["prompt"] + case["out"]) * gpu["kv_bytes"] / 1e9
    for_memory = cache_gb / gpu["free_gb"]

    return math.ceil(max(for_speed, for_memory)) + 1  # one more, for the day when one breaks


if __name__ == "__main__":
    gpu = {"read": 10000, "write": 2000, "free_gb": 36, "kv_bytes": 147456}
    case = {"users": 500, "per_day": 8, "prompt": 4000, "out": 500, "cached": 0, "ttft_s": 1, "tpot_ms": 25, "burst": 3}
    for users in (500, 5000, 50000):
        print(f"{users:6} people: {busiest_rate(users, 8):5.2f} requests/s, {machines({**case, 'users': users}, gpu):2} GPUs")
