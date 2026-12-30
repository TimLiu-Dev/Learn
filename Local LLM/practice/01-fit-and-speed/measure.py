#!/usr/bin/env python3
"""Measure the reading speed and writing speed of a local model.

    python3.11 measure.py                       list the models on the server
    python3.11 measure.py MODEL                 three runs with a short prompt
    python3.11 measure.py MODEL --prompt 8000   the same with a prompt of about 8,000 tokens

It works with every server that speaks the OpenAI chat API: oMLX, LM Studio,
llama.cpp and Ollama. It needs Python 3.9 or newer and no packages.
"""
import argparse
import json
import os
import statistics
import time
import urllib.error
import urllib.request
import uuid

FILLER = "The quick brown fox jumps over the lazy dog near the quiet river bank. "  # about 15 tokens


def request(url, body=None, key=None):
    headers = {"Content-Type": "application/json"}
    if key:
        headers["Authorization"] = f"Bearer {key}"
    data = json.dumps(body).encode() if body else None
    return urllib.request.urlopen(urllib.request.Request(url, data, headers), timeout=900)


def run_once(base, key, model, prompt_tokens, write_tokens):
    # A new first line for each run, so the server cannot reuse the prompt from its cache.
    prompt = f"Run {uuid.uuid4()}.\n" + FILLER * (prompt_tokens // 15)
    prompt += "\nWrite a long story about a lighthouse keeper."
    body = {
        "model": model,
        "messages": [{"role": "user", "content": prompt}],
        "max_tokens": write_tokens,
        "temperature": 0,
        "stream": True,
        "stream_options": {"include_usage": True},
    }
    start = time.perf_counter()
    first = last = None
    usage = {}
    with request(f"{base}/chat/completions", body, key) as response:
        for raw in response:
            line = raw.decode().strip()
            if not line.startswith("data: ") or line == "data: [DONE]":
                continue
            event = json.loads(line[6:])
            usage = event.get("usage") or usage
            for choice in event.get("choices", []):
                delta = choice.get("delta", {})
                if delta.get("content") or delta.get("reasoning_content") or delta.get("reasoning"):
                    last = time.perf_counter()
                    first = first or last
    if not usage or first is None:
        raise SystemExit("The server sent no text or no token counts. Try another model.")
    # Count tokens from `usage`, never from chunks: one chunk can hold several tokens.
    read, written = usage["prompt_tokens"], usage["completion_tokens"]
    cached = (usage.get("prompt_tokens_details") or {}).get("cached_tokens", 0)
    return {
        "read": read,
        "written": written,
        "cached": cached,
        "ttft": first - start,
        "write_speed": (written - 1) / (last - first) if last > first else 0.0,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("model", nargs="?")
    parser.add_argument("--base", default="http://localhost:8000/v1")
    parser.add_argument("--key", default=os.environ.get("LLM_KEY"), help="API key, if your server needs one. Default: LLM_KEY")
    parser.add_argument("--prompt", type=int, default=100, help="prompt length in tokens, about")
    parser.add_argument("--write", type=int, default=200, help="tokens to write")
    parser.add_argument("--runs", type=int, default=3)
    args = parser.parse_args()
    base = args.base.rstrip("/")
    try:
        if not args.model:
            for model in json.load(request(f"{base}/models", key=args.key))["data"]:
                print(model["id"])
            return
        print("Warm-up run (this loads the model) ...", flush=True)
        run_once(base, args.key, args.model, 20, 96)  # the first tokens after loading are slow
        rows = []
        for number in range(1, args.runs + 1):
            row = run_once(base, args.key, args.model, args.prompt, args.write)
            rows.append(row)
            print(f"run {number}: read {row['read']:>6} tokens ({row['cached']} cached), "
                  f"first token after {row['ttft']:6.2f} s, "
                  f"wrote {row['written']:>4} tokens at {row['write_speed']:6.1f} tokens/s", flush=True)
    except urllib.error.HTTPError as error:
        raise SystemExit(f"The server answered {error.code}: {error.read().decode()[:400]}")
    except urllib.error.URLError as error:
        raise SystemExit(f"No server at {base} ({error.reason}). Start it first: omlx start")
    speeds = [row["write_speed"] for row in rows]
    first = statistics.median(row["ttft"] for row in rows)
    print(f"\n{args.model}")
    print(f"  writing: {statistics.median(speeds):.1f} tokens/s (median, from {min(speeds):.1f} to {max(speeds):.1f})")
    print(f"  waiting: {first:.2f} s for the first token")
    print(f"  reading: about {rows[0]['read'] / first:.0f} tokens/s (only meaningful with a long prompt)")


if __name__ == "__main__":
    main()
