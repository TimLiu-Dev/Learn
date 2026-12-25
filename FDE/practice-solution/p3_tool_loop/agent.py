"""The loop inside every AI agent, written by hand."""

from __future__ import annotations

from collections.abc import Callable
from typing import Any

MODEL = "claude-opus-5-6"  # for cheap practice runs: claude-haiku-5-5


class AgentStopped(Exception):
    """The loop ended without an answer. The message says why."""


def run_tool(tools: dict[str, Callable[..., str]], call: Any) -> dict[str, Any]:
    """Run one tool call and return its tool_result block.

    Success: {"type": "tool_result", "tool_use_id": call.id, "content": text}
    An unknown tool or any exception: the same with "is_error": True and a short text. The model can then correct
    itself. Do not put the exception's text in it, only its class name: it may contain secrets.
    """
    # >>> your part: 1
    result: dict[str, Any] = {"type": "tool_result", "tool_use_id": call.id}
    tool = tools.get(call.name)
    if tool is None:
        return result | {"content": f"There is no tool named {call.name}.", "is_error": True}
    try:
        return result | {"content": tool(**call.input)}
    except Exception as error:
        return result | {"content": f"The tool failed: {type(error).__name__}", "is_error": True}
    # <<< end


def run_agent(
    client: Any,
    question: str,
    tool_schemas: list[dict[str, Any]],
    tools: dict[str, Callable[..., str]],
    max_turns: int = 8,
) -> str:
    """Ask the model, run the tools it wants, send the results back, and repeat until it answers.

    - Call client.messages.create(model=MODEL, max_tokens=16000, tools=tool_schemas, messages=...).
    - stop_reason "end_turn": return the text blocks joined together.
    - stop_reason "tool_use": append the assistant's content UNCHANGED, then ONE user message with the results of ALL
      tool calls in it.
    - Any other stop_reason: raise AgentStopped with it, and run no tool. A cut-off call may be incomplete.
    - After max_turns requests without an answer: raise AgentStopped. Without a limit, one confused run can cost a lot.
    """
    # >>> your part: 2
    messages: list[dict[str, Any]] = [{"role": "user", "content": question}]
    for _ in range(max_turns):
        response = client.messages.create(
            model=MODEL, max_tokens=16000, tools=tool_schemas, messages=list(messages)
        )
        if response.stop_reason == "end_turn":
            return "".join(block.text for block in response.content if block.type == "text")
        if response.stop_reason != "tool_use":
            raise AgentStopped(str(response.stop_reason))
        messages.append({"role": "assistant", "content": response.content})
        calls = [block for block in response.content if block.type == "tool_use"]
        messages.append({"role": "user", "content": [run_tool(tools, call) for call in calls]})
    raise AgentStopped(f"no answer after {max_turns} turns")
    # <<< end
