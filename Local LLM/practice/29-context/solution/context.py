"""Keep an agent inside a small context window.

    window = Window(chat, limit=8000)
    run_agent(task, tools, window, limits)      # the loop does not know about it

`Window` has the same arguments as `chat`. Before each request it replaces old tool results by one short line.
"""
import json


class ContextFull(Exception):
    """The request does not fit into the window, and nothing more can be removed."""


def estimate(messages, chars_per_token=4.0):
    """About how many tokens the messages need. Good enough to decide, not to pay a bill."""
    return round(len(json.dumps(messages, ensure_ascii=False)) / chars_per_token)


def placeholder(message, call):
    """One line instead of a long result. It says how to get the result back."""
    return {**message, "content": f"[old result removed: {len(message['content'])} characters. Call {call} again if you need it]"}


class Window:
    def __init__(self, chat, limit=8000, start=0.75, goal=0.4, keep=2):
        self.chat, self.limit = chat, limit
        self.start = start      # begin to remove when the window is this full
        self.goal = goal        # continue until it is only this full
        self.keep = keep        # never remove the newest results
        self.removed = set()    # ids of removed results: a removed result stays removed
        self.cleanings = 0
        self.largest = 0

    def shorten(self, messages):
        calls = {c["id"]: f"{c['function']['name']}({c['function']['arguments']})"
                 for m in messages for c in m.get("tool_calls") or []}

        def view():
            return [placeholder(m, calls.get(m["tool_call_id"], "the tool")) if m.get("tool_call_id") in self.removed else m for m in messages]

        if estimate(view()) > self.start * self.limit:
            self.cleanings += 1
            results = [m for m in messages if m["role"] == "tool"]
            for message in results[:max(0, len(results) - self.keep)]:  # oldest first
                if estimate(view()) <= self.goal * self.limit:
                    break
                self.removed.add(message["tool_call_id"])
        return view()

    def __call__(self, messages, **options):
        messages = self.shorten(messages)
        size = estimate(messages)
        self.largest = max(self.largest, size)
        if size > self.limit:
            raise ContextFull(f"about {size} tokens, but the window has {self.limit}")
        return self.chat(messages, **options)
