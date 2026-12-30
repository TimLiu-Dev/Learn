"""Builds the prompt for each step of a small agent. It works, but it is slow: almost nothing stays in the cache.

Find the three mistakes and repair them. The model must still get the same information:
the rules, the task, the time, all tools and the complete history.
"""
import json


def build_prompt(rules, task, history, tools, now):
    """history: list of steps {"thinking", "tool", "arguments", "result"}. Returns (messages, tools)."""
    messages = [
        {"role": "system", "content": f"The time is {now}.\n{rules}"},
        {"role": "user", "content": task},
    ]
    for number, step in enumerate(history):
        answer = {"role": "assistant", "content": "", "tool_calls": [{
            "id": f"call_{number}", "type": "function",
            "function": {"name": step["tool"], "arguments": json.dumps(step["arguments"])}}]}
        if number == len(history) - 1:  # old thinking is long, so keep only the newest
            answer["reasoning_content"] = step["thinking"]
        messages.append(answer)
        messages.append({"role": "tool", "tool_call_id": f"call_{number}", "content": step["result"]})
    # The tool that was used last comes first.
    last = history[-1]["tool"] if history else ""
    turn = len(history) % len(tools)
    tools = sorted(tools[turn:] + tools[:turn], key=lambda t: t["function"]["name"] != last)
    return messages, tools
