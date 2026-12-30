"""The only way from our own code to a model: through the gateway, with a key. So limits, metrics and fallback work for everything."""
import secrets

import httpx
from agent_team.llm import LLMError
from agent_team.pool import Server, to_reply


class Refused(LLMError):
    """The gateway said no. `status` is its HTTP status, for example 429."""

    def __init__(self, status, message):
        super().__init__(message)
        self.status = status


def through(address, key, model, trace_id):
    """A function chat(messages, timeout=600, **options) -> Reply, as llm.chat of Lesson 7.

    Every call is a POST to {address}/v1/chat/completions with the key and the model, and with the header
    traceparent: 00-{trace_id}-{16 new hex digits}-01. So all calls share one trace (Lesson 46). `trace_id` has 32 hex digits.
    No connection, no JSON, or no message in it: raise Refused(502, ...). Another status than 200: Refused with this status and the
    message of the gateway. For 400, 413 and 422 this is the answer of the model server, and there `error` can also be a plain text.
    to_reply() from Project 2 makes the Reply."""
    raise NotImplementedError("through")  # milestone 2
