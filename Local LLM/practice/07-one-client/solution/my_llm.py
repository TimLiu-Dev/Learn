"""Your own small client for every server that speaks the OpenAI chat API.

This is the answer. Write your own version first.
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
    try:
        with open_chat(messages, timeout, **options) as response:
            data = json.load(response)
    except OSError as error:  # the answer started, and then came silence
        raise LLMError(f"The answer broke: {error}", retry=True) from None
    if "error" in data:
        raise LLMError(data["error"]["message"])
    choice = data["choices"][0]
    message = choice["message"]
    return Reply(
        text=message.get("content") or "",
        thinking=message.get("reasoning_content") or message.get("reasoning") or "",
        finish=choice.get("finish_reason") or "",
        usage=data.get("usage") or {},
    )


def stream(messages, timeout=120, **options):
    """Generator. Yields ("thinking", text) and ("text", text), and at the end ("end", reply)."""
    reply = Reply()
    options = {**options, "stream": True, "stream_options": {"include_usage": True}}
    with open_chat(messages, timeout, **options) as response:
        try:
            for raw in response:
                line = raw.decode().strip()
                if not line.startswith("data:"):
                    continue
                data = line[5:].strip()
                if data == "[DONE]":
                    break
                event = json.loads(data)
                if "error" in event:
                    raise LLMError(event["error"]["message"])
                reply.usage = event.get("usage") or reply.usage
                for choice in event.get("choices", []):
                    delta = choice.get("delta", {})
                    thinking = delta.get("reasoning_content") or delta.get("reasoning")
                    if thinking:
                        reply.thinking += thinking
                        yield "thinking", thinking
                    if delta.get("content"):
                        reply.text += delta["content"]
                        yield "text", delta["content"]
                    reply.finish = choice.get("finish_reason") or reply.finish
        except OSError as error:  # silence for `timeout` seconds, or the connection broke
            raise LLMError(f"The stream broke: {error}") from None
    if not reply.finish:
        raise LLMError("The stream ended before the answer was complete")
    yield "end", reply


def with_retry(call, tries=3, sleep=time.sleep):
    """Run call(). After an LLMError with retry=True wait 1, 2, 4 ... seconds and try again.

    Any other error, and the last failure, go to the caller.
    """
    for attempt in range(tries):
        try:
            return call()
        except LLMError as error:
            if not error.retry or attempt == tries - 1:
                raise
            sleep(2 ** attempt)


if __name__ == "__main__":
    question = [{"role": "user", "content": "Name three uses of a stream in an Android app. One line each."}]
    for kind, piece in stream(question, max_tokens=600):
        if kind == "end":
            print(f"\n\nStopped because: {piece.finish}. Usage: {piece.usage}")
        else:
            print(piece, end="", flush=True)
