"""A model server without a model. It recognises each agent by its instructions, and you decide what it answers.

    fake = FakeServer()
    fake.says["writer"] = "# Report\\n\\nANSWER: 42"            always this text
    fake.says["checker"] = ["{...}", "{...}"]                  one after the other, the last one stays
    fake.says["worker"] = lambda messages: "..."               or a list of tool calls: [("read_file", {"name": "a.md"})]
    fake.asked                                                 who asked, in order, for example ["lead", "worker", "worker"]
    fake.prompts["writer"]                                     the messages of each request
    fake.hold.add("writer")                                    this agent gets no answer until you call fake.release()
Every answer costs 100 + 10 tokens.
"""
import json
import re
import threading
from collections import defaultdict
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROLES = {"You are the lead": "lead", "You are a search worker": "worker", "You are the writer": "writer", "You are the checker": "checker", "You are a research agent": "single"}


def read_then_quote(messages):
    """The normal worker: read every file that the goal names, then report the first line of each as a fact."""
    if messages[-1]["role"] != "tool":
        return [("read_file", {"name": name}) for name in re.findall(r"[\w/.-]+\.md", messages[1]["content"])] or [("list_files", {})]
    names = re.findall(r"[\w/.-]+\.md", messages[1]["content"])
    texts = [m["content"] for m in messages if m["role"] == "tool"]
    return json.dumps({"facts": [{"fact": f"{n} was read", "file": n, "quote": t.splitlines()[0]} for n, t in zip(names, texts)], "missing": ""})


class FakeServer:
    def __init__(self):
        self.asked, self.prompts, self.hold = [], defaultdict(list), set()
        self.most = self.now = 0  # requests of workers at the same time
        self.lock, self.free = threading.Lock(), threading.Event()
        self.delay = 0.0
        self.says = {"lead": json.dumps({"parts": [{"goal": "Read a.md"}, {"goal": "Read b.md and c.md"}]}), "worker": read_then_quote,
                     "writer": "# Report\n\nAll is known [a.md].\n\nANSWER: 42", "checker": '{"problems": []}', "single": "Short.\n\nANSWER: 42"}
        fake = self

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *_):
                pass

            def do_GET(self):
                self.send(200, {"data": [{"id": "fake"}]})

            def do_POST(self):
                body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                messages = body["messages"]
                who = next((role for start, role in ROLES.items() if messages[0]["content"].startswith(start)), "nobody")
                with fake.lock:
                    fake.asked.append(who)
                    fake.prompts[who].append(messages)
                    fake.now += who == "worker"
                    fake.most = max(fake.most, fake.now)
                    say = fake.says.get(who, "?")
                    if isinstance(say, list):
                        say = say.pop(0) if len(say) > 1 else say[0]
                threading.Event().wait(fake.delay)
                if who in fake.hold:
                    fake.free.wait(20)
                if callable(say):
                    say = say(messages)
                with fake.lock:
                    fake.now -= who == "worker"
                message = {"role": "assistant", "content": say if isinstance(say, str) else ""}
                if not isinstance(say, str):
                    message["tool_calls"] = [{"id": f"c{n}", "type": "function", "function": {"name": name, "arguments": json.dumps(arguments)}} for n, (name, arguments) in enumerate(say)]
                self.send(200, {"choices": [{"message": message, "finish_reason": "tool_calls" if "tool_calls" in message else "stop"}],
                                "usage": {"prompt_tokens": 100, "completion_tokens": 10}})

            def send(self, status, data):
                raw = json.dumps(data).encode()
                try:
                    self.send_response(status)
                    self.send_header("Content-Length", str(len(raw)))
                    self.end_headers()
                    self.wfile.write(raw)
                except OSError:
                    pass  # the client was killed

        class Quiet(ThreadingHTTPServer):
            def handle_error(self, *_):
                pass  # a killed client is normal here

        self.server = Quiet(("127.0.0.1", 0), Handler)
        self.base = f"http://127.0.0.1:{self.server.server_port}/v1"
        threading.Thread(target=self.server.serve_forever, daemon=True).start()

    def release(self):
        self.hold.clear()
        self.free.set()

    def close(self):
        self.release()
        self.server.shutdown()
        self.server.server_close()
