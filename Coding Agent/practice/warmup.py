"""Lesson 0002. Complete the five functions, then run:  pytest practice/test_warmup.py"""

from dataclasses import dataclass


@dataclass
class Message:
    role: str
    text: str
    tokens: int | None = None


def total_tokens(messages: list[Message]) -> int:
    """The sum of all tokens. A message without a count counts as 0."""
    # TODO: total_tokens
    raise NotImplementedError("total_tokens")


def texts_by_role(messages: list[Message]) -> dict[str, list[str]]:
    """Group the texts by role, in the original order: {"user": ["Hi"], ...}"""
    # TODO: texts_by_role
    raise NotImplementedError("texts_by_role")


def add_message(message: Message, history: list[Message] | None = None) -> list[Message]:
    """Return a new list with the message at the end. Never change the list that you received."""
    # TODO: add_message
    raise NotImplementedError("add_message")


def parse_line(line: str) -> Message:
    """ "user: Hello: again" becomes Message("user", "Hello: again").
    Raise ValueError, with the line in its message, if there is no colon."""
    # TODO: parse_line
    raise NotImplementedError("parse_line")


def read_conversation(path) -> list[Message]:
    """Read a text file with one message per line. Skip empty lines. Close the file in every case."""
    # TODO: read_conversation
    raise NotImplementedError("read_conversation")
