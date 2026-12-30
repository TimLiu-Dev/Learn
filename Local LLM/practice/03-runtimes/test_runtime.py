#!/usr/bin/env python3
"""Test one runtime and save the result. Run it once for each runtime, then use compare.py.

    python3.11 test_runtime.py omlx     --base http://localhost:8000/v1  --model Qwen3-0.6B-4bit
    python3.11 test_runtime.py llamacpp --base http://localhost:9931/v1  --model Qwen3-0.6B-Q4_K_M

Each round has two questions about the same long text:
    new     the server has never seen the text: this shows the reading speed
    again   the same text with another question: this shows the prompt cache
After that, three small checks show if the server gives correct answers.
"""
import argparse
import json
import os
import pathlib
import platform
import time
import urllib.request
import uuid

SENTENCE = "The lighthouse keeper wrote the weather, the time and the name of every ship into a blue book. "


def ask(base, key, body):
    """Send one request with streaming. Return the text, the tool calls, the times and the token counts."""
    headers = {"Content-Type": "application/json"} | ({"Authorization": f"Bearer {key}"} if key else {})
    body = {"temperature": 0, "stream": True, "stream_options": {"include_usage": True}} | body
    start, first, last = time.perf_counter(), None, None
    text, calls, finish, usage = "", {}, None, {}
    with urllib.request.urlopen(urllib.request.Request(f"{base}/chat/completions", json.dumps(body).encode(), headers), timeout=900) as response:
        for raw in response:
            line = raw.decode().strip()
            if not line.startswith("data: ") or line == "data: [DONE]":
                continue
            event = json.loads(line[6:])
            usage = event.get("usage") or usage
            for choice in event.get("choices", []):
                delta = choice.get("delta") or {}
                finish = choice.get("finish_reason") or finish
                if delta.get("content") or delta.get("reasoning_content") or delta.get("reasoning") or delta.get("tool_calls"):
                    last = time.perf_counter()
                    first = first or last
                text += delta.get("content") or ""
                for call in delta.get("tool_calls") or []:
                    index = call.get("index", 0)
                    calls[index] = calls.get(index, "") + ((call.get("function") or {}).get("arguments") or "")
    return {
        "text": text, "calls": list(calls.values()), "finish": finish,
        "read": usage.get("prompt_tokens"), "written": usage.get("completion_tokens"),
        "cached": (usage.get("prompt_tokens_details") or {}).get("cached_tokens"),
        "first_token_s": round((first or time.perf_counter()) - start, 3),
        "write_speed": round((usage["completion_tokens"] - 1) / (last - first), 1) if usage and first and last > first else None,
    }


def checks(base, key, model):
    """Three checks with a clear right answer. They test the server as much as the model."""
    line = 'naïve façade, 東京, {"a": [1, 2]}'
    copy = ask(base, key, {"model": model, "max_tokens": 1500, "messages": [{"role": "user", "content": f"Repeat this line exactly, and write nothing else:\n{line}"}]})
    tool = {"type": "function", "function": {"name": "get_weather", "description": "Weather in a city", "parameters": {
        "type": "object", "properties": {"city": {"type": "string"}}, "required": ["city"]}}}
    call = ask(base, key, {"model": model, "max_tokens": 1500, "tools": [tool], "messages": [{"role": "user", "content": "What is the weather in Oslo? Use the tool."}]})
    try:
        tool_ok = json.loads(call["calls"][0]).get("city", "").lower().startswith("oslo")
    except (IndexError, ValueError, AttributeError):
        tool_ok = False
    short = ask(base, key, {"model": model, "max_tokens": 5, "messages": [{"role": "user", "content": "Count to one hundred."}]})
    return {"copies a line exactly": line in copy["text"], "calls a tool with valid JSON": tool_ok,
            "stops at max_tokens and says so": short["finish"] == "length" and short["written"] == 5}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("name")
    parser.add_argument("--base", required=True)
    parser.add_argument("--model", required=True)
    parser.add_argument("--key", default=os.environ.get("LLM_KEY"))
    parser.add_argument("--prompt", type=int, default=4000, help="length of the text in tokens, about")
    parser.add_argument("--runs", type=int, default=5)
    parser.add_argument("--note", default="", help="version, quantization and settings of the runtime")
    args = parser.parse_args()
    base = args.base.rstrip("/")
    ask(base, args.key, {"model": args.model, "max_tokens": 64, "messages": [{"role": "user", "content": "Write two sentences about rain."}]})
    runs = []
    for number in range(args.runs):
        text = f"Book {uuid.uuid4()}.\n" + SENTENCE * (args.prompt // 20)  # a new first line: nothing is in the cache
        for kind, question in (("new", "Write a story about this book."), ("again", "Write a poem about this book.")):
            run = ask(base, args.key, {"model": args.model, "max_tokens": 200, "messages": [{"role": "user", "content": f"{text}\n{question}"}]})
            run.pop("text"), run.pop("calls")
            runs.append({"kind": kind} | run)
            print(f"{number + 1} {kind:<6} read {run['read']} (cached: {run['cached']})  first token {run['first_token_s']} s  wrote {run['written']} at {run['write_speed']} tokens/s", flush=True)
    result = {"name": args.name, "model": args.model, "note": args.note, "machine": f"{platform.system()} {platform.machine()}",
              "date": time.strftime("%Y-%m-%d"), "runs": runs, "checks": checks(base, args.key, args.model)}
    for check, ok in result["checks"].items():
        print("ok  " if ok else "FAIL", check)
    folder = pathlib.Path("results")
    folder.mkdir(exist_ok=True)
    (folder / f"{args.name}.json").write_text(json.dumps(result, indent=1))
    print(f"Saved results/{args.name}.json")


if __name__ == "__main__":
    main()
