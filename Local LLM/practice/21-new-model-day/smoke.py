#!/usr/bin/env python3
"""Smoke test: does a new model work at all with this runtime? About two minutes.

    python3.11 smoke.py MODEL

Six checks. A failure usually means a wrong chat template, a broken file or an old runtime, not a stupid model.
"""
import json
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))  # practice/llm.py
from llm import LLMError, chat

SCHEMA = {"type": "json_schema", "json_schema": {"name": "city", "strict": True, "schema": {
    "type": "object", "properties": {"city": {"type": "string"}, "country": {"type": "string"}},
    "required": ["city", "country"], "additionalProperties": False}}}
TOOL = {"type": "function", "function": {"name": "get_battery", "description": "Battery level of a device in percent",
        "parameters": {"type": "object", "properties": {"device": {"type": "string", "enum": ["phone", "tablet"]}}, "required": ["device"]}}}


def answers(model):
    reply = chat("What is the capital of France? Reply with one word.", model=model, max_tokens=1500)
    return "paris" in reply.text.lower(), reply.text


def stops(model):
    reply = chat("Write two sentences about rain.", model=model, max_tokens=3000)
    return reply.finish == "stop" and len(reply.text.split()) < 120, f"finish = {reply.finish}, {len(reply.text.split())} words"


def clean(model):
    reply = chat("Say hello to Anna, then explain in one sentence what a cache is.", model=model, max_tokens=1500)
    rubbish = re.findall(r"<\|[^>]*>|</?think>|\[/?INST\]|<(?:start|end)_of_turn>", reply.text)
    return bool(reply.text.strip()) and not rubbish, f"template marks in the text: {rubbish}" if rubbish else reply.text


def schema(model):
    reply = chat("Where is the Eiffel Tower?", model=model, max_tokens=1500, response_format=SCHEMA)
    return set(json.loads(reply.text)) == {"city", "country"}, reply.text


def tool(model):
    reply = chat("How full is the battery of my tablet?", model=model, max_tokens=1500, tools=[TOOL])
    calls = [(call["name"], json.loads(call["arguments"])) for call in reply.tool_calls]
    return calls == [("get_battery", {"device": "tablet"})], calls or f"no tool call: {reply.text}"


def long_prompt(model):
    lines = [f"Shelf {number} holds box {number * 7 % 1000}." for number in range(1, 581)]  # about 8,000 tokens
    lines[311] = "Shelf 312 holds the blue lamp."
    reply = chat("\n".join(lines) + "\n\nWhich shelf holds the blue lamp? Reply with only the number.", model=model, max_tokens=3000)
    return "312" in reply.text, f"{reply.text} ({reply.usage.get('prompt_tokens')} tokens read)"


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    failed = 0
    for check in (answers, stops, clean, schema, tool, long_prompt):
        start = time.perf_counter()
        try:
            ok, detail = check(sys.argv[1])
        except (LLMError, ValueError) as error:
            ok, detail = False, f"{type(error).__name__}: {error}"
        failed += not ok
        print(f"{'pass' if ok else 'FAIL'}  {check.__name__:<12} {time.perf_counter() - start:5.1f} s  {str(detail).strip()[:110]!r}", flush=True)
    print("Smoke test passed." if not failed else f"{failed} of 6 failed. Look at the template and the runtime version before you blame the model.")
    raise SystemExit(bool(failed))
