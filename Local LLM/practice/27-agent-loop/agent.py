"""An agent loop with limits. Later lessons import this file.

    result = run_agent("Which files mention the timeout?", tools, chat, Limits(turns=8))
    result.status   done | blocked | budget | needs_human
    result.answer   text for the person
    result.steps    everything that happened, one dict for each step

`tools` is a dict: name -> object with `.schema` (OpenAI tool schema) and `.run(**arguments)`.
`chat` is `llm.chat`, or any function with the same arguments that returns an `llm.Reply`.
"""
import json
import time
from collections import Counter
from dataclasses import dataclass, field

SYSTEM = """You work step by step with tools. Use a tool when you need a fact; never guess the content of a file.
When the task is finished, answer in plain text without a tool call.
If you cannot finish it, answer with BLOCKED: and the reason."""


class NeedsHuman(Exception):
    """A tool raises this when a person must decide. The text is the question."""


@dataclass
class Limits:
    turns: int = 12            # calls to the model
    tokens: int = 60_000       # read + written, all turns together
    seconds: float = 300       # for the complete run
    repeats: int = 3           # the same call with the same result
    reply_tokens: int = 4_000  # for one reply, thinking included
    result_chars: int = 8_000  # one tool result, longer results are cut


@dataclass
class Result:
    status: str
    answer: str
    steps: list = field(default_factory=list)


@dataclass
class Tool:
    """The simplest object that fits into `tools`."""
    schema: dict
    run: object


def tool(name, description, run, /, **parameters):
    """tool("read_file", "Read one text file.", read_file, path="Path inside the project"): every parameter is a text."""
    properties = {key: {"type": "string", "description": text} for key, text in parameters.items()}
    return Tool({"type": "function", "function": {"name": name, "description": description, "parameters": {
        "type": "object", "properties": properties, "required": list(properties)}}}, run)


def run_tool(tools, call):
    """Return (ok, text). An error is also a result: the model reads it and can correct itself."""
    if call["name"] not in tools:
        return False, f"Error: there is no tool {call['name']!r}. Available: {', '.join(tools)}"
    try:
        return True, str(tools[call["name"]].run(**json.loads(call["arguments"] or "{}")))
    except NeedsHuman:
        raise
    except Exception as error:
        return False, f"Error: {type(error).__name__}: {error}"


def run_agent(task, tools, chat, limits):
    """`task` is a text, or a complete list of messages if you want your own system prompt."""
    messages = [{"role": "system", "content": SYSTEM}, {"role": "user", "content": task}] if isinstance(task, str) else list(task)
    options = {"max_tokens": limits.reply_tokens}
    if tools:
        options["tools"] = [t.schema for t in tools.values()]
    steps, seen, tokens, start = [], Counter(), 0, time.monotonic()

    for turn in range(1, limits.turns + 1):
        left = limits.seconds - (time.monotonic() - start)
        if left <= 0:
            return Result("budget", f"Stopped: {limits.seconds} seconds are used.", steps)
        if tokens >= limits.tokens:
            return Result("budget", f"Stopped: {tokens} tokens are used.", steps)

        began = time.monotonic()
        try:
            reply = chat(messages, timeout=left, **options)
        except Exception:
            if time.monotonic() - start < limits.seconds:
                raise  # a real error, for example no server
            return Result("budget", f"Stopped: {limits.seconds} seconds are used.", steps)
        read, written = reply.usage.get("prompt_tokens", 0), reply.usage.get("completion_tokens", 0)
        tokens += read + written
        steps.append({"kind": "model", "turn": turn, "text": reply.text, "calls": [c["name"] for c in reply.tool_calls],
                      "finish": reply.finish, "read": read, "written": written, "seconds": time.monotonic() - began})
        if reply.finish == "length":  # the reply is cut: a tool call inside it cannot be trusted
            return Result("budget", f"Stopped: one reply needed more than {limits.reply_tokens} tokens.", steps)
        if not reply.tool_calls:
            answer = reply.text.strip()
            blocked = not answer or answer.startswith("BLOCKED:")
            return Result("blocked" if blocked else "done", answer or "The model gave an empty answer.", steps)

        messages.append(reply.message())
        for call in reply.tool_calls:
            began = time.monotonic()
            step = {"kind": "tool", "turn": turn, "name": call["name"], "arguments": call["arguments"]}
            steps.append(step)
            try:
                ok, text = run_tool(tools, call)
            except NeedsHuman as question:
                step.update(ok=False, result="needs a person", seconds=time.monotonic() - began)
                return Result("needs_human", str(question), steps)
            if len(text) > limits.result_chars:
                text = text[:limits.result_chars] + f"\n[cut: {len(text)} characters in total]"
            step.update(ok=ok, result=text, seconds=time.monotonic() - began)
            messages.append({"role": "tool", "tool_call_id": call["id"], "content": text})
            seen[call["name"], call["arguments"], text] += 1
            if seen[call["name"], call["arguments"], text] >= limits.repeats:
                return Result("blocked", f"Stopped: {call['name']}({call['arguments']}) gave the same result {limits.repeats} times.", steps)
    return Result("budget", f"Stopped: {limits.turns} turns are used.", steps)


def print_steps(result):
    """The trace, one line for each step."""
    for s in result.steps:
        if s["kind"] == "model":
            print(f"{s['turn']:>2} model  {s['seconds']:5.1f} s  read {s['read']:>6}  wrote {s['written']:>5}  {', '.join(s['calls']) or s['text'][:70]!r}")
        else:
            print(f"{s['turn']:>2} tool   {s['seconds']:5.1f} s  {'ok   ' if s['ok'] else 'ERROR'} {s['name']}({s['arguments']}) -> {s['result'][:60]!r}")
    print(f"=> {result.status}: {result.answer}")
