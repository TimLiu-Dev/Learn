"""Milestone 6: what happened in a request, how long it took and what it cost."""

import json
import os
import time
import uuid
from contextlib import contextmanager
from pathlib import Path

FILE = Path(os.environ.get("TRACE_FILE") or Path(__file__).resolve().parents[1] / "traces" / "spans.jsonl")  # "-" prints them, for a cloud platform that collects the output
# Price per million tokens. Copy them from the price page of your provider. A local model costs 0 here.
PRICE_IN, PRICE_OUT = float(os.environ.get("PRICE_IN") or 0), float(os.environ.get("PRICE_OUT") or 0)


class Trace:
    """Collects spans. A span that starts inside another one gets it as its parent. Names follow OpenTelemetry where a name exists."""

    def __init__(self):
        self.id, self.spans, self._open = uuid.uuid4().hex, [], []

    @contextmanager
    def span(self, name: str, **attributes):
        """Measure a block. The span is stored in self.spans when the block ends, also after an exception.

        {"trace", "id", "parent", "name", "ms", "error", "attributes"}
        parent: the id of the span around it, or None. error: the class name of the exception, or None.
        ms: whole milliseconds, for example from time.monotonic(). The exception must continue to the caller.

        @contextmanager turns this function into something for "with". The code before yield runs at the start of the
        with block, and the code after it at the end. Put yield into try, and the rest into finally. Yield the attributes, so that the block can add to them.
        """
        # >>> your part: span
        span = {"trace": self.id, "id": uuid.uuid4().hex[:16], "parent": self._open[-1] if self._open else None, "name": name, "ms": 0, "error": None, "attributes": attributes}
        self._open.append(span["id"])
        start = time.monotonic()
        try:
            yield attributes
        except BaseException as error:
            span["error"] = type(error).__name__
            raise
        finally:
            self._open.pop()
            span["ms"] = round((time.monotonic() - start) * 1000)
            self.spans.append(span)
        # <<< end

    def save(self) -> None:
        lines = "".join(json.dumps(span) + "\n" for span in self.spans)
        if str(FILE) == "-":
            print(lines, end="", flush=True)
            return
        FILE.parent.mkdir(parents=True, exist_ok=True)
        with FILE.open("a") as file:
            file.write(lines)


def cost(spans: list[dict], price_in: float = PRICE_IN, price_out: float = PRICE_OUT) -> float:
    """Money for all spans that have gen_ai.usage.input_tokens and gen_ai.usage.output_tokens. Prices are per million tokens."""
    # >>> your part: cost
    total = 0.0
    for span in spans:
        used = span["attributes"]
        total += used.get("gen_ai.usage.input_tokens", 0) * price_in + used.get("gen_ai.usage.output_tokens", 0) * price_out
    return total / 1_000_000
    # <<< end


def percentile(values: list[float], share: float) -> float:
    """The smallest value that is at least as large as `share` of all values. percentile(ms, 0.95) is p95.
    (The lab used 95 instead of 0.95.)"""
    # >>> your part: percentile
    ordered = sorted(values)
    position = -(-len(ordered) * share // 1)  # round up
    return ordered[max(int(position), 1) - 1]
    # <<< end


if __name__ == "__main__":
    spans = [json.loads(line) for line in FILE.read_text().splitlines()]
    for name in sorted({s["name"] for s in spans}):
        times = [s["ms"] for s in spans if s["name"] == name]
        print(f"{name:20} {len(times):4} times   p50 {percentile(times, 0.5):6} ms   p95 {percentile(times, 0.95):6} ms")
    requests = len({s["trace"] for s in spans})
    print(f"{requests} requests, {cost(spans) / requests:.5f} per request")
