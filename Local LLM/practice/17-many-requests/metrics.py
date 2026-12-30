"""The numbers of a load test.

A record is one request: {"start": seconds, "times": [seconds of each piece], "end": seconds, "tokens": tokens written}
One piece of the stream can hold several tokens. So never count tokens with len(times).
"""

def ttft(record):
    """Time to first token: from sending the request to the first piece."""
    raise NotImplementedError("ttft")


def itl(record):
    """Inter-token latency: the list of gaps between the pieces."""
    raise NotImplementedError("itl")


def tpot(record):
    """Time per output token, without the first token: (complete time - TTFT) / (tokens - 1). 0 for a single token."""
    raise NotImplementedError("tpot")


def percentile(values, p):
    """The smallest value that is at least as large as p percent of all values."""
    raise NotImplementedError("percentile")


def duration(records):
    return max(r["end"] for r in records) - min(r["start"] for r in records)


def throughput(records):
    """Tokens per second of all requests together, from the first start to the last end."""
    raise NotImplementedError("throughput")


def goodput(records, max_ttft, max_tpot):
    """Requests per second that keep BOTH promises."""
    raise NotImplementedError("goodput")
