"""One `chat` function for several model servers, with a limit for each server, a health check and a fallback.

    pool = Pool([Server("mac", "http://localhost:8000/v1", "MODEL", limit=4),
                 Server("z13", "http://z13:9931/v1", "MODEL", limit=2)])
    reply = pool.chat("Say hello in one word.")
    reply.text, reply.server

pool.chat has the arguments of llm.chat, so run_agent() of Lesson 27 can use it. It is safe for threads.
"""
import json
import os
import threading
import time
import urllib.error
import urllib.request
from dataclasses import dataclass, field

from .llm import LLMError, Reply


class ServerDown(Exception):
    """This server cannot help now. Another one may."""


@dataclass
class Server:
    name: str
    base: str
    model: str
    limit: int = 4          # requests at the same time: measure it (measure.py)
    size: str = "large"     # large or small: which jobs go here
    key_env: str = "LLM_KEY"  # the variable that holds the key of this server. The key itself never stands in a file
    running: int = field(default=0, compare=False)
    down_until: float = field(default=0.0, compare=False)
    done: int = field(default=0, compare=False)


def open_url(server, path, body=None, timeout=600):
    headers = {"Content-Type": "application/json"}
    if os.environ.get(server.key_env):
        headers["Authorization"] = f"Bearer {os.environ[server.key_env]}"
    request = urllib.request.Request(server.base.rstrip("/") + path, None if body is None else json.dumps(body).encode(), headers)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        text = f"{server.name}: HTTP {error.code}: {error.read().decode(errors='replace')[:300]}"
        if error.code == 429 or error.code >= 500:
            raise ServerDown(text) from None
        raise LLMError(text) from None  # our request is wrong. Another server would refuse it too
    except (OSError, ValueError) as error:  # no connection, timeout, or an answer that was cut
        raise ServerDown(f"{server.name}: {error}") from None


def to_reply(data, server):
    choice = data["choices"][0]
    message = choice["message"]
    reply = Reply(text=message.get("content") or "", thinking=message.get("reasoning_content") or message.get("reasoning") or "",
                  tool_calls=[{"id": c["id"], "name": c["function"]["name"], "arguments": c["function"]["arguments"]} for c in message.get("tool_calls") or []],
                  finish=choice.get("finish_reason") or "", usage=data.get("usage") or {})
    reply.server = server.name
    return reply


class Pool:
    """TODO milestone 1: copy your class from practice/37-one-gpu/pool.py, and the functions open_url and to_reply. The imports above fit."""

    def __init__(self, servers, rest=15):
        raise NotImplementedError("Pool")
