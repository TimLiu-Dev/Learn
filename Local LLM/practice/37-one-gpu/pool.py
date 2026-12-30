"""One `chat` function for several model servers, with a limit for each server, a health check and a fallback.

    pool = Pool([Server("mac", "http://localhost:8000/v1", "MODEL", limit=4),
                 Server("z13", "http://z13:9931/v1", "MODEL", limit=2)])
    reply = pool.chat("Say hello in one word.")
    reply.text, reply.server

pool.chat has the arguments of llm.chat, so run_agent() of Lesson 27 can use it. It is safe for threads.
"""
import json
import os
import sys
import threading
import time
import urllib.error
import urllib.request
from dataclasses import dataclass, field
from pathlib import Path

sys.path.insert(0, str(next(p for p in Path(__file__).resolve().parents if (p / "llm.py").exists())))
from llm import LLMError, Reply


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
    def __init__(self, servers, rest=15):
        self.servers = servers
        self.rest = rest  # seconds without requests after a failure
        self.changed = threading.Condition()

    def take(self, size, refused, deadline):
        """TODO: wait for a free place on a healthy server of this size, take it, and return the server.

        refused: name -> error, for servers that already failed for this request.
        No healthy server left: raise LLMError at once. All places are taken: self.changed.wait(...).
        """
        return next(s for s in self.servers if s.size == size)

    def give_back(self, server, failed):
        """TODO: give the place back, remember a failure (down_until), and wake up the threads that wait."""

    def chat(self, messages, size="large", timeout=600, **options):
        """One answer. TODO: if a server fails, the next one gets the request. Every server gets it at most once.

        A server that failed before gets the cheap question GET /models first (3 seconds).
        """
        if isinstance(messages, str):
            messages = [{"role": "user", "content": messages}]
        deadline, refused = time.monotonic() + timeout, {}
        server = self.take(size, refused, deadline)
        data = open_url(server, "/chat/completions", {"model": server.model, "messages": messages, **options}, max(1, deadline - time.monotonic()))
        return to_reply(data, server)
