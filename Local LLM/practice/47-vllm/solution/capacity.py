"""How many requests per second can this server take, and what does a token cost?

    python practice/47-vllm/solution/capacity.py report.json --ttft 1000 --tpot 50 --price 1.09

report.json comes from `guidellm run ... --output kind=json,path=report.json` (version 0.9).
"""
import argparse
import json


def read_report(path):
    """One dict for each load level, sorted by rate."""
    levels = []
    for benchmark in json.load(open(path))["benchmarks"]:
        requests = benchmark["requests"]
        levels.append({
            "rate": benchmark["config"]["strategy"]["rate"],
            # GuideLLM calls it inter-token latency. It is the time per token after the first one, which vLLM calls TPOT.
            "done": [(r["time_to_first_token_ms"], r["inter_token_latency_ms"] or 0) for r in requests["successful"]],
            "failed": len(requests["errored"]),
            "unfinished": len(requests["incomplete"]),
            "tokens_per_second": benchmark["metrics"]["output_tokens_per_second"]["total"]["mean"],
        })
    return sorted(levels, key=lambda level: level["rate"])


def good_share(level, ttft, tpot):
    """Share of the requests that kept both promises. Failed requests count as bad.

    A test always ends while some requests still run. As many as arrive in one normal answer are harmless.
    If more than a third of all requests did not finish, the queue was growing, so all unfinished ones count as bad.
    """
    good = sum(1 for first, per_token in level["done"] if first <= ttft and per_token <= tpot)
    total = len(level["done"]) + level["failed"]
    if level["unfinished"] > (total + level["unfinished"]) / 3:
        total += level["unfinished"]
    return good / total if total else 0


def capacity(levels, ttft, tpot, share=0.95):
    """The highest tested rate that keeps the promise, if every lower rate keeps it too. 0 if none does."""
    best = 0
    for level in levels:
        if good_share(level, ttft, tpot) < share:
            break
        best = level["rate"]
    return best


def dollars_per_million(price_per_hour, tokens_per_second):
    return price_per_hour / (tokens_per_second * 3600) * 1e6


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("report")
    parser.add_argument("--ttft", type=float, default=1000, help="promise for the first token, ms")
    parser.add_argument("--tpot", type=float, default=50, help="promise for each further token, ms")
    parser.add_argument("--price", type=float, default=0, help="dollars per hour")
    a = parser.parse_args()
    levels = read_report(a.report)
    print(f"{'rate':>6} {'done':>6} {'failed':>7} {'open':>5} {'good':>6} {'tokens/s':>9} {'$ per million':>14}")
    for level in levels:
        cost = f"{dollars_per_million(a.price, level['tokens_per_second']):14.2f}" if a.price and level["tokens_per_second"] else ""
        print(f"{level['rate']:6.1f} {len(level['done']):6} {level['failed']:7} {level['unfinished']:5} "
              f"{good_share(level, a.ttft, a.tpot):6.0%} {level['tokens_per_second']:9.0f} {cost}")
    best = capacity(levels, a.ttft, a.tpot)
    print(f"\nCapacity: {best} requests per second (first token in {a.ttft:.0f} ms, then {a.tpot:.0f} ms per token, for 95% of the requests)")
    if best:
        print(f"If one user sends a message every 60 seconds, this is about {best * 60:.0f} active users. Keep a third free for peaks.")
