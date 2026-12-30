"""A small client for every local server that speaks the OpenAI chat API. No packages needed.

    from llm import chat, stream, embed, models
    print(chat("Say hello in one word.").text)

Settings come from the environment:
    LLM_BASE   address, default http://localhost:8000/v1
    LLM_MODEL  model name, default: the first model of the server
    LLM_KEY    API key, if the server needs one
"""
import json
import os
import urllib.error
import urllib.request
from dataclasses import dataclass, field


class LLMError(Exception):
    """The server refused the request, or did not answer."""


@dataclass
class Reply:
    text: str = ""
    thinking: str = ""
    tool_calls: list = field(default_factory=list)  # [{"id", "name", "arguments"}], arguments is the raw JSON text
    finish: str = ""                                # stop, length or tool_calls
    usage: dict = field(default_factory=dict)       # prompt_tokens, completion_tokens, ...

    def message(self):
        """This reply in the format that goes back into `messages`."""
        message = {"role": "assistant", "content": self.text}
        if self.thinking:
            message["reasoning_content"] = self.thinking
        if self.tool_calls:
            message["tool_calls"] = [
                {"id": c["id"], "type": "function", "function": {"name": c["name"], "arguments": c["arguments"]}}
                for c in self.tool_calls
            ]
        return message


def _open(path, body=None, timeout=600):
    base = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
    headers = {"Content-Type": "application/json"}
    if os.environ.get("LLM_KEY"):
        headers["Authorization"] = f"Bearer {os.environ['LLM_KEY']}"
    data = None if body is None else json.dumps(body).encode()
    try:
        return urllib.request.urlopen(urllib.request.Request(base + path, data, headers), timeout=timeout)
    except urllib.error.HTTPError as error:
        raise LLMError(f"HTTP {error.code}: {error.read().decode(errors='replace')[:500]}") from None
    except (urllib.error.URLError, TimeoutError) as error:
        raise LLMError(f"No answer from {base}: {getattr(error, 'reason', error)}. Is the server running?") from None


def _check(data):
    """Some servers send status 200 and put the error into the body."""
    if data.get("error"):
        raise LLMError(f"The server reports: {json.dumps(data['error'])[:500]}")
    return data


def models():
    with _open("/models") as response:
        return [model["id"] for model in json.load(response)["data"]]


def _body(messages, model, options):
    if isinstance(messages, str):
        messages = [{"role": "user", "content": messages}]
    return {"model": model or os.environ.get("LLM_MODEL") or models()[0], "messages": messages, **options}


def chat(messages, model=None, timeout=600, **options):
    """One complete answer. `messages` is a text or a list. Options go into the request: temperature, max_tokens, tools ..."""
    with _open("/chat/completions", _body(messages, model, options), timeout) as response:
        try:
            data = _check(json.load(response))
        except OSError as error:
            raise LLMError(f"The answer stopped: {error}") from None
    choice = data["choices"][0]
    message = choice["message"]
    return Reply(
        text=message.get("content") or "",
        thinking=message.get("reasoning_content") or message.get("reasoning") or "",
        tool_calls=[
            {"id": c["id"], "name": c["function"]["name"], "arguments": c["function"]["arguments"]}
            for c in message.get("tool_calls") or []
        ],
        finish=choice.get("finish_reason") or "",
        usage=data.get("usage") or {},
    )


def stream(messages, model=None, timeout=600, **options):
    """Yield ("thinking", text) and ("text", text) while the model writes."""
    body = {**_body(messages, model, options), "stream": True}
    with _open("/chat/completions", body, timeout) as response:
        try:
            for raw in response:
                line = raw.decode().strip()
                if not line.startswith("data: ") or line == "data: [DONE]":
                    continue
                for choice in _check(json.loads(line[6:])).get("choices", []):
                    delta = choice.get("delta", {})
                    thinking = delta.get("reasoning_content") or delta.get("reasoning")
                    if thinking:
                        yield "thinking", thinking
                    if delta.get("content"):
                        yield "text", delta["content"]
        except OSError as error:
            raise LLMError(f"The answer stopped: {error}") from None


def embed(texts, model, timeout=600):
    """One vector for each text."""
    with _open("/embeddings", {"model": model, "input": texts}, timeout) as response:
        return [row["embedding"] for row in sorted(json.load(response)["data"], key=lambda row: row["index"])]
