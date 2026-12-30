"""Builds the prompt for each step of a small agent, so that every step only adds text at the end."""
import json


def build_prompt(rules, task, history, tools, now):
    """history: list of steps {"thinking", "tool", "arguments", "result"}. Returns (messages, tools)."""
    messages = [
        {"role": "system", "content": rules},  # 1. nothing that changes
        {"role": "user", "content": task},
    ]
    for number, step in enumerate(history):
        messages.append({
            "role": "assistant", "content": "",
            "reasoning_content": step["thinking"],  # 2. an old message never changes again
            "tool_calls": [{"id": f"call_{number}", "type": "function",
                            "function": {"name": step["tool"], "arguments": json.dumps(step["arguments"])}}]})
        messages.append({"role": "tool", "tool_call_id": f"call_{number}", "content": step["result"]})
    messages.append({"role": "user", "content": f"The time is {now}. Continue."})  # changes, so it comes last
    return messages, sorted(tools, key=lambda t: t["function"]["name"])  # 3. always the same order
