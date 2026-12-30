"""Copy your three functions from the lab into this file. Then change `case` to the numbers of your paper.

    python3.11 estimate.py
"""
import math

# Your functions: busiest_rate, inside, machines


if __name__ == "__main__":
    # Speeds: assumptions, until your load test of Lesson 47 gives better ones.
    # free_gb and kv_bytes: an L40S with Qwen3-8B in 8 bits (Lesson 47).
    gpu = {"read": 10000, "write": 2000, "free_gb": 36, "kv_bytes": 147456}
    case = {"users": 500, "per_day": 8, "prompt": 4000, "out": 500, "cached": 0, "ttft_s": 1, "tpot_ms": 25, "burst": 3}
    print("requests per second in the busiest hour:", round(busiest_rate(case["users"], case["per_day"]), 2))
    print("GPUs, with one for failures:", machines(case, gpu))
