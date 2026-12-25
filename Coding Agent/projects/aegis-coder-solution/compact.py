"""Milestone 3: go on when the context is nearly full."""

import json
from collections.abc import Callable

PROMPT = """Below is the record of a coding task that is not finished. Write a handover for a colleague who sees only your text.
Use these headings: Goal and limits of the user / Decisions / Changed files / Failed attempts and why / State of the tests / Next step.
Keep exact paths, names and error messages. Do not solve the task."""


def _get(block, key, default=None):
    return block.get(key, default) if isinstance(block, dict) else getattr(block, key, default)


def as_text(messages: list, result_limit: int = 1500) -> str:
    """The conversation as plain text for the summary. One paragraph for each part, joined with an empty line:

    USER: text            for a user message that is a string
    ASSISTANT: text       for a text block (empty ones are left out)
    CALL: name {"path": "a.py"}      for a tool_use block (json.dumps of the input)
    RESULT: text          for a tool_result block. Longer than result_limit characters: cut it and add " ... (cut)"
    Other blocks, such as thinking, are left out. Blocks are dictionaries or objects: use _get(block, "type").
    """
    # >>> your part: as_text
    parts = []
    for message in messages:
        if isinstance(message["content"], str):
            parts.append(f"{message['role'].upper()}: {message['content']}")
            continue
        for block in message["content"]:
            kind = _get(block, "type")
            if kind == "text" and _get(block, "text"):
                parts.append(f"{message['role'].upper()}: {_get(block, 'text')}")
            elif kind == "tool_use":
                parts.append(f"CALL: {_get(block, 'name')} {json.dumps(_get(block, 'input'))}")
            elif kind == "tool_result":
                text = str(_get(block, "content"))
                parts.append("RESULT: " + (text if len(text) <= result_limit else text[:result_limit] + " ... (cut)"))
    return "\n\n".join(parts)
    # <<< end


class Compactor:
    """Stands between the loop and the model: run_agent(..., call_model=Compactor(ask_model, summarize, limit)).

    The loop keeps its complete history. The model sees less: after a compaction it gets a NEW conversation.
    Cutting out only the middle would be risky: a tool_result without its tool_use is refused by the server,
    and some models refuse old thinking blocks when the messages before them have changed.
    """

    def __init__(self, ask: Callable[[list], object], summarize: Callable[[str], str], limit: int = 60_000):
        self.ask, self.summarize, self.limit = ask, summarize, limit
        self.start = 0  # the first message of the full history that the model still sees as it is
        self.first: dict | None = None  # the message that replaces everything before it
        self.last_input = 0  # input tokens of the last request, as the server counted them
        self.count = 0

    def __call__(self, messages: list):
        """1. If last_input > limit: compact. Then set start = len(messages), and first to one user message with
              the task (messages[0]["content"], word for word), the summary of as_text(messages) (all of them), and as_text of
              the last message without a cut (pass a very large result_limit), because the model has not seen it yet.
              Add 1 to count.
           2. Send first (if there is one) and messages[start:] to self.ask.
           3. Store reply.usage.input_tokens in last_input, and return the reply.
        """
        # >>> your part: Compactor.__call__
        if self.last_input > self.limit:
            text = (f"{messages[0]['content']}\n\n<summary of the work so far>\n{self.summarize(as_text(messages))}\n</summary of the work so far>\n\n"
                    f"The last results:\n{as_text(messages[-1:], result_limit=10**9)}\n\nContinue.")
            self.first, self.start = {"role": "user", "content": text}, len(messages)
            self.count += 1
        reply = self.ask([self.first, *messages[self.start :]] if self.first else messages)
        self.last_input = reply.usage.input_tokens
        return reply
        # <<< end


def summarize(text: str) -> str:
    import base  # noqa: F401
    from microcoder.model import MODEL, client, text_of

    reply = client.messages.create(model=MODEL, max_tokens=8000, messages=[{"role": "user", "content": f"{PROMPT}\n\n<record>\n{text}\n</record>"}])
    if reply.stop_reason != "end_turn":
        raise RuntimeError(f"The summary is not complete: {reply.stop_reason}")
    return text_of(reply)
