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
    # TODO: a list of {"type": "function", "function": {"name", "description", "parameters"}}
    raise NotImplementedError("schemas")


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
    # TODO: this is the function from the lab.
    raise NotImplementedError("run_call")


def answer(question, tools, ask, max_rounds=6, system="Use the tools to find the answer. Name the file that you used."):
    """Let the model use the tools until it answers. Return (text, messages).

    `ask` is practice/llm.py's chat, or a false one in the tests: ask(messages, tools=...) returns a Reply.
    """
    # TODO, in every round:
    # 1. reply = ask(messages, tools=schemas(tools)), and append reply.message() to the messages.
    # 2. If reply.finish is "length", raise Stopped: the list of calls can be incomplete.
    # 3. If there are no tool calls, return reply.text and the messages.
    # 4. Otherwise append the result of run_call for every call.
    # After max_rounds, raise Stopped.
    raise NotImplementedError("answer")
