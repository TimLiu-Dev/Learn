"""Lesson 0002. Complete the five functions, then run:  pytest practice/test_warmup.py"""

from dataclasses import dataclass


@dataclass
class Message:
    role: str
    text: str
    tokens: int | None = None


def total_tokens(messages: list[Message]) -> int:
    """The sum of all tokens. A message without a count counts as 0."""
    # >>> your part: total_tokens
    return sum(message.tokens or 0 for message in messages)
    # <<< end


def texts_by_role(messages: list[Message]) -> dict[str, list[str]]:
    """Group the texts by role, in the original order: {"user": ["Hi"], ...}"""
    # >>> your part: texts_by_role
    groups: dict[str, list[str]] = {}
    for message in messages:
        groups.setdefault(message.role, []).append(message.text)
    return groups
    # <<< end


def add_message(message: Message, history: list[Message] | None = None) -> list[Message]:
    """Return a new list with the message at the end. Never change the list that you received."""
    # >>> your part: add_message
    return [*(history or []), message]
    # <<< end


def parse_line(line: str) -> Message:
    """ "user: Hello: again" becomes Message("user", "Hello: again").
    Raise ValueError, with the line in its message, if there is no colon."""
    # >>> your part: parse_line
    role, found, text = line.partition(":")
    if not found:
        raise ValueError(f"No role in this line: {line!r}")
    return Message(role.strip(), text.strip())
    # <<< end


def read_conversation(path) -> list[Message]:
    """Read a text file with one message per line. Skip empty lines. Close the file in every case."""
    # >>> your part: read_conversation
    with open(path, encoding="utf-8") as file:
        return [parse_line(line) for line in file if line.strip()]
    # <<< end
