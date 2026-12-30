#!/usr/bin/env python3
"""When does speculative decoding help? Four jobs for the same model, each two times.

    python3.11 measure_mtp.py                  all four jobs
    python3.11 measure_mtp.py copy poem        only these

Run it with speculative decoding on, then switch it off in the model settings of oMLX and run it again.
Options come from the environment, see practice/llm.py: LLM_BASE, LLM_MODEL, LLM_KEY.

The tokens per pass are in the log of the server, see the lesson. Do not count the pieces of the stream:
oMLX joins the tokens of several passes into one piece.
"""
import json
import os
import statistics
import sys
import time
import urllib.request
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from llm import models  # noqa: E402

BASE = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
CODE = '''data class NetworkConfig(val host: String, val port: Int, val timeoutSeconds: Long, val retries: Int)

fun NetworkConfig.toUrl(): String {
    require(port in 1..65535) { "port out of range: $port" }
    return "https://$host:$port/"
}

class RetryPolicy(private val config: NetworkConfig) {
    fun <T> run(block: () -> T): T {
        var last: Exception? = null
        repeat(config.retries) {
            try { return block() } catch (e: Exception) { last = e }
        }
        throw last ?: IllegalStateException("retries must be positive")
    }
}'''
JOBS = {
    "copy": (0, f"Return this Kotlin file with the class RetryPolicy renamed to Retry. Only the code.\n\n{CODE}"),
    "code": (0, "Write a Kotlin function that parses a CSV line with quoted fields. Then five unit tests. Only the code."),
    "poem": (0, "Write a long poem without rhymes about a broken satellite. Use surprising words."),
    "poem at temperature 1.5": (1.5, "Write a long poem without rhymes about a broken satellite. Use surprising words."),
}


def run(model, temperature, prompt, tokens=250):
    body = {"model": model, "max_tokens": tokens, "temperature": temperature, "top_p": 1, "top_k": 0, "stream": True,
            "stream_options": {"include_usage": True}, "chat_template_kwargs": {"enable_thinking": False},
            "messages": [{"role": "user", "content": f"Request {uuid.uuid4()}.\n{prompt}"}]}
    headers = {"Content-Type": "application/json", "Authorization": f"Bearer {os.environ.get('LLM_KEY', 'none')}"}
    times, usage = [], {}
    with urllib.request.urlopen(urllib.request.Request(f"{BASE}/chat/completions", json.dumps(body).encode(), headers), timeout=600) as response:
        for raw in response:
            line = raw.decode().strip()
            if line.startswith("data: ") and line != "data: [DONE]":
                event = json.loads(line[6:])
                usage = event.get("usage") or usage
                if any(c.get("delta", {}).get("content") or c.get("delta", {}).get("reasoning_content") for c in event.get("choices", [])):
                    times.append(time.perf_counter())
    written = usage["completion_tokens"]
    return (written - 1) / (times[-1] - times[0])


def main():
    chosen = sys.argv[1:] or list(JOBS)
    if any(name not in JOBS for name in chosen):
        sys.exit(__doc__)
    model = os.environ.get("LLM_MODEL") or models()[0]
    print(f"{model}\n{'job':<26}{'tokens/s':>10}{'both runs':>16}")
    run(model, 0, "Count from 1 to 50.", 80)  # warm-up
    for name in chosen:
        rows = [run(model, *JOBS[name]) for _ in range(2)]
        print(f"{name:<26}{statistics.mean(rows):>10.1f}{rows[0]:>9.0f}{rows[1]:>7.0f}", flush=True)


if __name__ == "__main__":
    main()
