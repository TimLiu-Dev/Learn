#!/usr/bin/env python3
"""What does the prompt cache of your server save?

    python3.11 cache_check.py cold      one long prompt, read five times with small changes
    python3.11 cache_check.py agent     six steps of a small agent, with your prompt_builder.py

Both send real requests. Options come from the environment, see practice/llm.py:
    LLM_BASE (default http://localhost:8000/v1), LLM_MODEL, LLM_KEY
"""
import json
import os
import sys
import time
import urllib.request
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from llm import models  # noqa: E402

BASE = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
LINE = "Rule {}: a function has one job, a clear name, and a test that fails when the function is wrong.\n"


def tool(name, text):
    return {"type": "function", "function": {"name": name, "description": text, "parameters": {
        "type": "object", "properties": {"path": {"type": "string", "description": "a file in the project"}}, "required": ["path"]}}}


TOOLS = [tool("read_file", "Read a file"), tool("list_files", "List a folder"), tool("run_tests", "Run the tests of a file")]


def ask(messages, tools=None):
    """Send one request, stop after 8 tokens. Returns tokens read, tokens from the cache, seconds to the first token."""
    body = {"model": MODEL, "messages": messages, "max_tokens": 8, "temperature": 0, "stream": True,
            "stream_options": {"include_usage": True}}
    if tools:
        body["tools"] = tools
    headers = {"Content-Type": "application/json", "Authorization": f"Bearer {os.environ.get('LLM_KEY', 'none')}"}
    start, first, usage = time.perf_counter(), None, {}
    with urllib.request.urlopen(urllib.request.Request(f"{BASE}/chat/completions", json.dumps(body).encode(), headers), timeout=600) as response:
        for raw in response:
            line = raw.decode().strip()
            if not line.startswith("data: ") or line == "data: [DONE]":
                continue
            event = json.loads(line[6:])
            usage = event.get("usage") or usage
            if first is None and any(c.get("delta", {}).get(k) for c in event.get("choices", [])
                                     for k in ("content", "reasoning_content", "reasoning", "tool_calls")):
                first = time.perf_counter()
    cached = (usage.get("prompt_tokens_details") or {}).get("cached_tokens") or 0
    return usage["prompt_tokens"], cached, (first or time.perf_counter()) - start


def show(label, result):
    read, cached, wait = result
    print(f"{label:<44} {read:>7,} tokens, {cached:>7,} from the cache ({cached / read:4.0%}), first token after {wait:5.2f} s", flush=True)


def cold():
    document = "".join(LINE.format(i) for i in range(500))  # about 12,000 tokens
    day, night = f"Session {uuid.uuid4()}. Time: 09:00.\n", f"Session {uuid.uuid4()}. Time: 09:01.\n"

    def messages(first_line, question, last_line=""):
        return [{"role": "system", "content": first_line + document}, {"role": "user", "content": question + last_line}]

    ask([{"role": "user", "content": "Say hello."}])  # loads the model
    show("1. new prompt", ask(messages(day, "What is rule 7?"), TOOLS))
    show("2. the same again", ask(messages(day, "What is rule 7?"), TOOLS))
    show("3. another question at the end", ask(messages(day, "How many rules are there?"), TOOLS))
    show("4. another time in the first line", ask(messages(night, "What is rule 7?"), TOOLS))
    show("5. as 1, but the tools in another order", ask(messages(day, "What is rule 7?"), TOOLS[::-1]))


def agent():
    from prompt_builder import build_prompt
    ask([{"role": "user", "content": "Say hello."}])
    rules = f"Project {uuid.uuid4()}.\n" + "".join(LINE.format(i) for i in range(150))
    task, history = "Find out why the tests of the parser fail.", []
    total_read = total_wait = 0
    for step in range(1, 7):
        messages, tools = build_prompt(rules, task, history, TOOLS, now=f"2026-12-28 09:0{step}")
        read, cached, wait = ask(messages, tools)
        show(f"step {step}", (read, cached, wait))
        total_read += read - cached
        total_wait += wait
        # A fixed history instead of real answers: so every run and every builder is comparable.
        history.append({"thinking": f"Step {step}. " + "I compare this file with the test and look for a difference. " * 12,
                        "tool": "read_file", "arguments": {"path": f"parser/part{step}.py"},
                        "result": "".join(f"{step}{i:03d}: value = parse(line, strict=True)  # part {step}\n" for i in range(90))})
    print(f"\n{total_read:,} tokens read again or new, {total_wait:.1f} s of waiting for the first tokens")


if __name__ == "__main__":
    if sys.argv[1:] not in (["cold"], ["agent"]):
        sys.exit(__doc__)
    MODEL = os.environ.get("LLM_MODEL") or models()[0]
    print(MODEL)
    sys.path.insert(0, str(Path.cwd()))
    cold() if sys.argv[1] == "cold" else agent()
