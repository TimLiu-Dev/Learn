"""One streamed request with exact times. No packages."""
import http.client
import json
import os
import time
import urllib.error
import urllib.request
from dataclasses import dataclass


class RequestFailed(Exception):
    """The server refused the request, stopped in the middle, or sent no usable answer."""


@dataclass
class Answer:
    text: str           # without the thinking
    finish: str         # stop, length ...
    read: int           # tokens of the prompt
    cached: int         # part of the prompt that the server already knew
    written: int        # tokens of the answer, with thinking
    ttft: float         # seconds until the first token
    seconds: float      # seconds until the end
    write_speed: float  # tokens per second after the first token


def _open(target, path, body=None, timeout=600):
    headers = {"Content-Type": "application/json"}
    key = os.environ.get(target.key_env) if target.key_env else None
    if key:
        headers["Authorization"] = f"Bearer {key}"
    data = None if body is None else json.dumps(body).encode()
    return urllib.request.urlopen(urllib.request.Request(path, data, headers), timeout=timeout)


def ask(target, prompt, max_tokens, timeout=600):
    """Send one prompt, read the stream, and return an Answer.

    The request: target.model, one user message, max_tokens, everything in target.options, stream = true,
    and stream_options = {"include_usage": true}. Use _open() and time.perf_counter().

    - The clock for ttft stops at the first piece with text: content, reasoning_content or reasoning. An empty piece does not count.
    - Count tokens from `usage`, never from pieces.
    - write_speed = (written - 1) / (time of the last piece - time of the first piece), or 0.0 if there is only one piece.
    - text holds the content only, without the thinking.

    Raise RequestFailed if there is no server, an HTTP error, a timeout, an "error" event in the stream,
    no finish reason at the end (the connection was cut), no text at all, or no token counts.
    """
    raise NotImplementedError("ask")


def models(target):
    try:
        with _open(target, target.base.rstrip("/") + "/models", timeout=10) as response:
            return [model["id"] for model in json.load(response)["data"]]
    except (OSError, http.client.HTTPException, ValueError, KeyError) as error:
        raise RequestFailed(f"{target.base}: {error}") from None


def server_facts(target):
    """{"version": ..., "memory_gb": ...}. None for everything that this server does not tell."""
    root = target.base.rstrip("/").removesuffix("/v1")
    facts = {"version": None, "memory_gb": None}
    for path in ("/api/status", "/props"):  # oMLX, llama.cpp
        try:
            with _open(target, root + path, timeout=10) as response:
                data = json.load(response)
        except (OSError, http.client.HTTPException, ValueError):
            continue
        if not isinstance(data, dict):
            continue
        facts["version"] = facts["version"] or data.get("version") or data.get("build_info")
        if data.get("model_memory_used"):
            facts["memory_gb"] = round(data["model_memory_used"] / 1e9, 1)
    return facts
