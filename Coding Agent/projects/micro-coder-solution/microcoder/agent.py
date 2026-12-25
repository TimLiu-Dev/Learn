"""Milestone 5: the loop."""

import json
import re
from collections.abc import Callable
from dataclasses import dataclass, field

from . import tools
from .policy import Policy, decide
from .tools import ToolError, Workspace

SYSTEM = """You repair a small project in a workspace.
Work in this order: run the tests, find the cause, make the smallest change that repairs it, run the tests again.
Read a file before you edit it. Do not change the tests. The task is more general than the visible tests, so repair the cause, not only the example.
When the tests pass, answer with two sentences: the cause and your change."""


def _tool(name: str, description: str, **fields) -> dict:
    required = [key for key, value in fields.items() if "default" not in value]
    return {"name": name, "description": description, "input_schema": {"type": "object", "properties": fields, "required": required, "additionalProperties": False}}


TEXT, NUMBER = {"type": "string"}, {"type": "integer"}
SPECS = [
    _tool("list_files", "List the files of the project."),
    _tool("search", "Find a regular expression in all files. Returns path:line: text.", pattern=TEXT),
    _tool("read_file", "Read a part of a file with line numbers.", path=TEXT, start=NUMBER | {"default": 1}, limit=NUMBER | {"default": 200}),
    _tool("edit_file", "Replace one exact piece of text in a file that you have read. old must be in the file exactly once. Do not include line numbers.", path=TEXT, old=TEXT, new=TEXT),
    _tool("create_file", "Create a new file.", path=TEXT, text=TEXT),
    _tool("run_tests", "Run all tests of the project."),
]


@dataclass
class Limits:
    steps: int = 25
    tokens: int = 200_000
    same_call: int = 3  # the same call with the same result, this many times in a row


@dataclass
class Result:
    status: str  # "done", "tests fail", "step limit", "token limit", "repeated call", or "stopped: <stop reason>"
    answer: str = ""
    steps: int = 0
    tokens_in: int = 0
    tokens_out: int = 0
    messages: list = field(default_factory=list)


def run_tool(ws: Workspace, policy: Policy, name: str, arguments: dict, approve: Callable[[str, dict], bool]) -> tuple[str, bool]:
    """Run one tool. Return (text for the model, is it an error?). This function never raises for a mistake of the model.

    1. Ask decide(). "deny": an error with the reason. "ask": call approve(name, arguments); False is an error too.
    2. Call the function with this name in the module tools: getattr(tools, name)(ws, **arguments).
    3. A RunResult gives its output. It is an error unless its status is "ok".
    4. Mistakes of the model become an error text: ToolError, wrong or missing arguments (TypeError, AttributeError),
       and paths that the system refuses, such as "app.py/x" (OSError) or a path with a null character (ValueError).
    """
    # >>> your part: run_tool
    verdict, reason = decide(policy, name, arguments)
    if verdict == "deny":
        return f"Not allowed: {reason}", True
    if verdict == "ask" and not approve(name, arguments):
        return "The user did not approve this action.", True
    try:
        value = getattr(tools, name)(ws, **arguments)
    except (ToolError, TypeError, AttributeError, OSError, ValueError) as error:
        return str(error), True
    if isinstance(value, tools.RunResult):
        return value.output, value.status != "ok"
    return value, False
    # <<< end


def run_agent(ws: Workspace, task: str, call_model: Callable[[list], object], policy: Policy = Policy(), limits: Limits = Limits(),
              approve: Callable[[str, dict], bool] = lambda name, arguments: False, log: Callable[[str], None] = lambda line: None,
              execute: Callable[..., tuple[str, bool]] = run_tool) -> Result:
    """Repeat: ask the model, run its tools, send all results in one message.

    - One step is one call of call_model(messages). Count its usage.input_tokens and usage.output_tokens.
    - Run each tool with execute(ws, policy, name, arguments, approve). This is run_tool. Project 3 puts another function here.
    - Append reply.content unchanged. A list of blocks with .type, and for tools .id, .name and .input.
    - One result: {"type": "tool_result", "tool_use_id": block.id, "content": text, "is_error": failed} (lesson 0007).
    - stop_reason "end_turn": run the tests yourself with tools.run_tests(ws). Never trust the sentence "all tests pass".
      Tests ok: "done", also when the tokens are used up. Not ok: send the output back as a user message, once. The second time: "tests fail".
    - Another stop_reason than "tool_use" and "end_turn": "stopped: <stop_reason>".
    - After limits.steps steps: "step limit". When tokens_in + tokens_out reaches limits.tokens: "token limit".
      Check the tokens before the tools run.
    - The same tool with the same arguments and the same result limits.same_call times in a row: "repeated call".
      Compare the results with _without_time(text).
      run_tests after an edit is not a repeat, because another call was between.
    - log one line for each tool call, for example "read_file {"path": "a.py"}".
    """
    # >>> your part: run_agent
    result = Result("step limit", messages=[{"role": "user", "content": task}])
    last, repeats, returned = None, 0, False
    while result.steps < limits.steps:
        reply = call_model(result.messages)
        result.steps += 1
        result.tokens_in += reply.usage.input_tokens
        result.tokens_out += reply.usage.output_tokens
        result.messages.append({"role": "assistant", "content": reply.content})

        if reply.stop_reason == "end_turn":
            result.answer = "".join(block.text for block in reply.content if block.type == "text")
            tests = tools.run_tests(ws)
            if tests.status == "ok":
                result.status = "done"
                return result
            if returned:
                result.status = "tests fail"
                return result
            returned = True
            result.messages.append({"role": "user", "content": f"The tests do not pass yet:\n{tests.output}"})
            continue
        if reply.stop_reason != "tool_use":
            result.status = f"stopped: {reply.stop_reason}"
            return result
        if result.tokens_in + result.tokens_out >= limits.tokens:
            result.status = "token limit"
            return result

        answers = []
        for block in reply.content:
            if block.type != "tool_use":
                continue
            log(f"{block.name} {json.dumps(block.input)[:200]}")
            text, failed = execute(ws, policy, block.name, block.input, approve)
            answers.append({"type": "tool_result", "tool_use_id": block.id, "content": text, "is_error": failed})
            call = (block.name, json.dumps(block.input, sort_keys=True), _without_time(text))
            repeats = repeats + 1 if call == last else 1
            last = call
            if repeats >= limits.same_call:
                result.status = "repeated call"
                return result
        result.messages.append({"role": "user", "content": answers})
    return result
    # <<< end


def _without_time(text: str) -> str:
    """Two test runs with the same result differ only in their times, such as "in 1.02s" or "after 1.3 s"."""
    return re.sub(r"\d+\.\d+ ?s\b", "", text)


def ask_model(messages: list):
    """The real model. The cache mark lets the provider reuse the unchanged start of the conversation (lesson 0015)."""
    from .model import MODEL, client

    return client.messages.create(model=MODEL, max_tokens=8000, system=SYSTEM, tools=SPECS, messages=messages, cache_control={"type": "ephemeral"})
