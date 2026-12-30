#!/usr/bin/env python3
"""A small load generator: 1, 2, 4 and 8 requests at the same time.

    python3.11 load.py                         with your metrics.py
    python3.11 load.py --parallel 1 4 16       other steps
    python3.11 load.py --ttft 0.5 --tpot 0.03  other promises for the goodput

Options for the server come from the environment, see practice/llm.py: LLM_BASE, LLM_MODEL, LLM_KEY.
"""
import argparse
import json
import os
import sys
import threading
import time
import urllib.request
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
sys.path.insert(0, str(Path.cwd()))
from llm import models  # noqa: E402
from metrics import goodput, percentile, throughput, tpot, ttft  # noqa: E402

BASE = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
NOTE = "The night shift reports a warm bearing on pump four, a slow valve and no other events. "  # about 18 tokens


def send(model, prompt_tokens, write_tokens):
    """One request. Returns {"start", "times" (one for each piece), "end", "tokens"}."""
    prompt = f"Report {uuid.uuid4()}.\n{NOTE * (prompt_tokens // 18)}\nWrite a detailed story about this night."
    body = {"model": model, "max_tokens": write_tokens, "stream": True, "stream_options": {"include_usage": True},
            "chat_template_kwargs": {"enable_thinking": False}, "messages": [{"role": "user", "content": prompt}]}
    headers = {"Content-Type": "application/json", "Authorization": f"Bearer {os.environ.get('LLM_KEY', 'none')}"}
    record = {"start": time.perf_counter(), "times": [], "tokens": 0}
    with urllib.request.urlopen(urllib.request.Request(f"{BASE}/chat/completions", json.dumps(body).encode(), headers), timeout=600) as response:
        for raw in response:
            line = raw.decode().strip()
            if line.startswith("data: ") and line != "data: [DONE]":
                event = json.loads(line[6:])
                record["tokens"] = (event.get("usage") or {}).get("completion_tokens", record["tokens"])
                if any(c.get("delta", {}).get("content") or c.get("delta", {}).get("reasoning_content") for c in event.get("choices", [])):
                    record["times"].append(time.perf_counter())
    record["end"] = record["times"][-1]
    return record


def run(model, parallel, requests, prompt_tokens, write_tokens):
    """`parallel` users. Each one sends the next request when the last answer is complete."""
    records, waiting, lock = [], list(range(requests)), threading.Lock()

    def user():
        while True:
            with lock:
                if not waiting:
                    return
                waiting.pop()
            record = send(model, prompt_tokens, write_tokens)
            with lock:
                records.append(record)

    users = [threading.Thread(target=user) for _ in range(parallel)]
    for thread in users:
        thread.start()
    for thread in users:
        thread.join()
    return records


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--parallel", type=int, nargs="+", default=[1, 2, 4, 8])
    parser.add_argument("--requests", type=int, default=8, help="for each step")
    parser.add_argument("--prompt", type=int, default=500)
    parser.add_argument("--write", type=int, default=100)
    parser.add_argument("--ttft", type=float, default=1.0, help="promise: seconds to the first token")
    parser.add_argument("--tpot", type=float, default=0.025, help="promise: seconds for each following token")
    args = parser.parse_args()
    model = os.environ.get("LLM_MODEL") or models()[0]
    send(model, 20, 30)  # warm-up
    print(f"{model}, {args.prompt} tokens to read, {args.write} to write. Promise: first token in {args.ttft} s, then {args.tpot * 1000:.0f} ms per token")
    print(f"{'parallel':>8}{'tokens/s, all':>15}{'TTFT median':>13}{'TTFT p95':>10}{'TPOT median':>13}{'goodput, requests/s':>21}")
    for parallel in args.parallel:
        records = run(model, parallel, max(args.requests, parallel), args.prompt, args.write)
        first = [ttft(r) for r in records]
        print(f"{parallel:>8}{throughput(records):>15.0f}{percentile(first, 50):>11.2f} s{percentile(first, 95):>8.2f} s"
              f"{percentile([tpot(r) for r in records], 50) * 1000:>10.1f} ms{goodput(records, args.ttft, args.tpot):>21.2f}", flush=True)


if __name__ == "__main__":
    main()
