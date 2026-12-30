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
    """Send one prompt, read the stream, and return an Answer. Raises RequestFailed."""
    body = {"model": target.model, "messages": [{"role": "user", "content": prompt}], "max_tokens": max_tokens,
            **target.options, "stream": True, "stream_options": {"include_usage": True}}
    text, finish, usage, first, last = [], "", {}, None, None
    start = time.perf_counter()
    try:
        with _open(target, target.base.rstrip("/") + "/chat/completions", body, timeout) as response:
            for raw in response:
                line = raw.decode().strip()
                if not line.startswith("data: ") or line == "data: [DONE]":
                    continue
                event = json.loads(line[6:])
                if event.get("error"):
                    raise RequestFailed(f"error in the stream: {str(event['error'])[:300]}")
                usage = event.get("usage") or usage
                for choice in event.get("choices", []):
                    finish = choice.get("finish_reason") or finish
                    delta = choice.get("delta", {})
                    if delta.get("content") or delta.get("reasoning_content") or delta.get("reasoning"):
                        last = time.perf_counter()
                        first = first or last
                    text.append(delta.get("content") or "")
    except urllib.error.HTTPError as error:
        raise RequestFailed(f"HTTP {error.code}: {error.read().decode(errors='replace')[:300]}") from None
    except (OSError, http.client.HTTPException, ValueError) as error:  # no server, timeout, cut connection, broken JSON
        raise RequestFailed(f"{type(error).__name__}: {error}") from None
    if not finish:
        raise RequestFailed("the stream ended without a finish reason")
    if first is None or not usage.get("completion_tokens"):
        raise RequestFailed("the server sent no text or no token counts")
    written = usage["completion_tokens"]
    return Answer(
        text="".join(text), finish=finish, read=usage["prompt_tokens"], written=written,
        cached=(usage.get("prompt_tokens_details") or {}).get("cached_tokens") or 0,
        ttft=first - start, seconds=time.perf_counter() - start,
        write_speed=(written - 1) / (last - first) if last > first else 0.0)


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
