"""Your own small client for every server that speaks the OpenAI chat API.

Write the parts marked TODO. Then run the checks:
    python test_my_llm.py                      your code
    ANSWER=solution python test_my_llm.py      the answer
"""
import json
import os
import time
import urllib.error
import urllib.request
from dataclasses import dataclass, field

BASE = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
MODEL = os.environ.get("LLM_MODEL", "")
KEY = os.environ.get("LLM_KEY", "")
RETRY = {408, 429, 500, 502, 503, 504}  # another try can help. Every other 4xx is a mistake in the request


class LLMError(Exception):
    """The server refused the request, did not answer, or stopped in the middle."""

    def __init__(self, message, retry=False):
        super().__init__(message)
        self.retry = retry


@dataclass
class Reply:
    text: str = ""
    thinking: str = ""
    finish: str = ""
    usage: dict = field(default_factory=dict)


def open_chat(messages, timeout, **options):
    """Send the request and return the open response. This part is complete: read it."""
    body = {"model": MODEL, "messages": messages, **options}
    headers = {"Content-Type": "application/json"} | ({"Authorization": f"Bearer {KEY}"} if KEY else {})
    request = urllib.request.Request(BASE + "/chat/completions", json.dumps(body).encode(), headers)
    try:
        return urllib.request.urlopen(request, timeout=timeout)
    except urllib.error.HTTPError as error:  # the server answered with 4xx or 5xx
        raise LLMError(f"HTTP {error.code}: {error.read().decode(errors='replace')[:300]}", retry=error.code in RETRY) from None
    except OSError as error:  # no connection, or silence for `timeout` seconds
        raise LLMError(f"No answer from {BASE}: {error}", retry=True) from None


def chat(messages, timeout=120, **options):
    """One complete answer as a Reply."""
    # TODO: use `with open_chat(...) as response`, read the JSON with json.load(response).
    # If the JSON has the key "error", raise LLMError with its message, also when the status was 200.
    # `content` and `reasoning_content` can be missing or null.
    # Silence after the first byte raises OSError here: turn it into LLMError with retry=True.
    raise NotImplementedError("chat")


def stream(messages, timeout=120, **options):
    """Generator. Yields ("thinking", text) and ("text", text), and at the end ("end", reply)."""
    # TODO: send "stream": True and "stream_options": {"include_usage": True}.
    # `for line in response` gives one complete line as bytes.
    # Raise LLMError for an error event, and if the stream ends without a finish reason.
    raise NotImplementedError("stream")


def with_retry(call, tries=3, sleep=time.sleep):
    """Run call(). After an LLMError with retry=True wait 1, 2, 4 ... seconds and try again.

    Any other error, and the last failure, go to the caller.
    """
    # TODO
    raise NotImplementedError("with_retry")


if __name__ == "__main__":
    question = [{"role": "user", "content": "Name three uses of a stream in an Android app. One line each."}]
    for kind, piece in stream(question, max_tokens=600):
        if kind == "end":
            print(f"\n\nStopped because: {piece.finish}. Usage: {piece.usage}")
        else:
            print(piece, end="", flush=True)
