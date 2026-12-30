"""Tools for a model: describe them, and run a call safely. Later lessons import this file.

    from toolkit import Tool, Stopped, schemas, run_call, answer
"""
import json
from dataclasses import dataclass
from typing import Callable

TYPES = {"string": str, "integer": int, "number": (int, float), "boolean": bool, "array": list, "object": dict}
MAX_RESULT = 8000  # characters. A long result fills the context


class Stopped(Exception):
    """The exchange ended without an answer."""


@dataclass
class Tool:
    name: str
    description: str
    parameters: dict  # JSON schema of the arguments, always {"type": "object", "properties": {...}, "required": [...]}
    run: Callable     # called as run(**arguments)


def schemas(tools):
    """The tools in the format for the field `tools` of a request."""
    return [{"type": "function", "function": {"name": t.name, "description": t.description, "parameters": t.parameters}} for t in tools]


def argument_errors(arguments, parameters):
    """Return a list of sentences: missing, unknown and wrong arguments. This part is complete."""
    properties, errors = parameters.get("properties", {}), []
    for name in parameters.get("required", []):
        if name not in arguments:
            errors.append(f"{name} is missing")
    for name, value in arguments.items():
        rule = properties.get(name)
        if rule is None:
            errors.append(f"{name} is not an argument of this tool. Possible: {', '.join(properties)}")
        elif not isinstance(value, TYPES.get(rule.get("type"), object)) or (isinstance(value, bool) and rule.get("type") in ("integer", "number")):
            errors.append(f"{name} must be of type {rule['type']}, not {json.dumps(value)}")
        elif "enum" in rule and value not in rule["enum"]:
            errors.append(f"{name} must be one of {rule['enum']}")
    return errors


def run_call(call, tools):
    """Run one call of the model, {"id", "name", "arguments"}, and return the message for the model.

    This function never raises an error. Every problem becomes a content that starts with "Error: ".
    """
    def message(content):
        if len(content) > MAX_RESULT:
            content = f"{content[:MAX_RESULT]}\n[cut: {len(content) - MAX_RESULT} more characters]"
        return {"role": "tool", "tool_call_id": call["id"], "content": content}

    tool = next((t for t in tools if t.name == call["name"]), None)
    if tool is None:
        return message(f"Error: there is no tool {call['name']!r}. Your tools: {', '.join(t.name for t in tools)}")
    try:
        arguments = json.loads(call["arguments"] or "{}")
    except json.JSONDecodeError as error:
        return message(f"Error: the arguments are not valid JSON: {error}")
    if not isinstance(arguments, dict):
        return message("Error: the arguments must be a JSON object")
    errors = argument_errors(arguments, tool.parameters)
    if errors:
        return message("Error: " + "; ".join(errors))
    try:
        result = tool.run(**arguments)
    except Exception as error:
        return message(f"Error: {type(error).__name__}: {error}")
    return message(result if isinstance(result, str) else json.dumps(result, ensure_ascii=False))


def answer(question, tools, ask, max_rounds=6, system="Use the tools to find the answer. Name the file that you used."):
    """Let the model use the tools until it answers. Return (text, messages).

    `ask` is practice/llm.py's chat, or a false one in the tests: ask(messages, tools=...) returns a Reply.
    """
    messages = [{"role": "system", "content": system}, {"role": "user", "content": question}]
    for _ in range(max_rounds):
        reply = ask(messages, tools=schemas(tools))
        messages.append(reply.message())
        if reply.finish == "length":
            raise Stopped("The answer was cut. Some tool calls can be missing, so nothing was run.")
        if not reply.tool_calls:
            return reply.text, messages
        messages += [run_call(call, tools) for call in reply.tool_calls]
    raise Stopped(f"No answer after {max_rounds} rounds")
