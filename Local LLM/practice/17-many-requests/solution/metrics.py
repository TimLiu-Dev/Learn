"""The numbers of a load test.

A record is one request: {"start": seconds, "times": [seconds of each piece], "end": seconds, "tokens": tokens written}
One piece of the stream can hold several tokens. So never count tokens with len(times).
"""
import math


def ttft(record):
    """Time to first token: from sending the request to the first piece."""
    return record["times"][0] - record["start"]


def itl(record):
    """Inter-token latency: the list of gaps between the pieces."""
    return [b - a for a, b in zip(record["times"], record["times"][1:])]


def tpot(record):
    """Time per output token, without the first token: (complete time - TTFT) / (tokens - 1). 0 for a single token."""
    if record["tokens"] < 2:
        return 0.0
    return (record["end"] - record["start"] - ttft(record)) / (record["tokens"] - 1)


def percentile(values, p):
    """The smallest value that is at least as large as p percent of all values."""
    ordered = sorted(values)
    return ordered[max(0, math.ceil(len(ordered) * p / 100) - 1)]


def duration(records):
    return max(r["end"] for r in records) - min(r["start"] for r in records)


def throughput(records):
    """Tokens per second of all requests together, from the first start to the last end."""
    return sum(r["tokens"] for r in records) / duration(records)


def goodput(records, max_ttft, max_tpot):
    """Requests per second that keep BOTH promises."""
    good = [r for r in records if ttft(r) <= max_ttft and tpot(r) <= max_tpot]
    return len(good) / duration(records)
