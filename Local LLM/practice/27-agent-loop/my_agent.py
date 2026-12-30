"""Your own agent loop. Write `run_agent`, then run the tests:

    python3.11 practice/27-agent-loop/test_agent.py

`Limits`, `Result`, `NeedsHuman` and `run_tool` come from agent.py. Do not look at `run_agent` there before you try.
"""
import time
from collections import Counter

from agent import SYSTEM, Limits, NeedsHuman, Result, run_tool


def run_agent(task, tools, chat, limits):
    messages = [{"role": "system", "content": SYSTEM}, {"role": "user", "content": task}]
    steps = []
    # For every turn, at most limits.turns times:
    #   1. Is the time or the token budget used? Then return Result("budget", why, steps).
    #   2. reply = chat(messages, timeout=seconds left, max_tokens=limits.reply_tokens, tools=[...schemas...])
    #      Add reply.usage to your token count, and one step of kind "model" to `steps`.
    #   3. reply.finish == "length": the reply is cut, return "budget".
    #   4. No tool calls: this is the answer. "blocked" if it is empty or starts with BLOCKED:, otherwise "done".
    #   5. messages.append(reply.message()), then for every call:
    #      ok, text = run_tool(tools, call)       NeedsHuman -> return "needs_human" with its question
    #      cut text to limits.result_chars, add a step of kind "tool" (name, arguments, ok, result)
    #      messages.append({"role": "tool", "tool_call_id": call["id"], "content": text})
    #      The same call with the same result limits.repeats times -> return "blocked".
    # All turns are used: return "budget".
    raise NotImplementedError("run_agent")
