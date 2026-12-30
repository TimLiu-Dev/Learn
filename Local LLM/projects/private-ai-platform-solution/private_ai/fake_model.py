"""A model server without a model. It knows by the instructions who is asking, and you decide what it answers. Finished.

    fake = FakeModel()                          on a free port
    fake.says["writer"] = "# Report ..."        always this text. A function gets the messages. A list means tool calls
    fake.asked                                  who asked, in order: chat, documents, lead, worker, writer, checker
    fake.requests                               every request: {"who", "messages", "model", "trace"}
    fake.hold.add("writer")                     this one gets no answer until fake.release()
    fake.mode = "error"                         HTTP 500 for everything; "hang": no answer; "ok"
While it runs as a program, change it with: curl localhost:8500/fake -d '{"mode": "hang", "delay": 2}'
"""
import json
import re
import threading
import time
import zlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROLES = {"You answer questions from numbered passages": "documents", "You are the lead": "lead", "You are a search worker": "worker",
         "You are the writer": "writer", "You are the checker": "checker"}


def quote_first_passage(messages):
    lines = re.search(r'<passage number="1">\n(.*?)\n</passage>', messages[1]["content"], re.S)[1].splitlines()
    line = next(line for line in reversed(lines) if line.strip())
    return json.dumps({"found": True, "sources": [{"passage": 1, "quote": line}], "answer": line})


def search_then_quote(messages):
    """The worker: search with the words of its goal, then report the first line that was found."""
    if messages[-1]["role"] != "tool":
        return [("search_text", {"words": re.search(r"Goal: (.*)", messages[1]["content"])[1]})]
    found = re.match(r"(.+?):\d+: (.+)", messages[-1]["content"])
    return json.dumps({"facts": [{"fact": found[2], "file": found[1], "quote": found[2]}] if found else [], "missing": "" if found else "nothing found"})


def words_to_vector(text, size=512):
    """Texts with the same words get similar vectors. No meaning, but enough for tests."""
    vector = [0.0] * size
    for word in re.findall(r"\w+", text.lower()):
        vector[zlib.crc32(word.encode()) % size] += 1
    return vector


class FakeModel:
    def __init__(self, host="127.0.0.1", port=0, delay=0.0):
        self.mode, self.delay = "ok", delay
        self.asked, self.requests, self.hold, self.free = [], [], set(), threading.Event()
        self.says = {
            "chat": lambda messages: f"This is the fake model. You wrote: {messages[-1]['content']}",
            "documents": quote_first_passage,
            "lead": lambda messages: json.dumps({"parts": [{"goal": re.search(r"Question: (.*)", messages[1]["content"])[1]}]}),
            "worker": search_then_quote,
            "writer": lambda messages: "# Report\n\n" + messages[1]["content"].partition("Facts:\n")[2] + "\n\nANSWER: 42",
            "checker": '{"problems": []}',
        }
        fake = self

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *_):
                pass

            def reply(self, status, data):
                raw = json.dumps(data).encode()
                self.send_response(status)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(raw)))
                self.end_headers()
                self.wfile.write(raw)

            def do_GET(self):
                self.reply(500 if fake.mode == "error" else 200, {"data": [{"id": "fake"}]})

            def do_POST(self):
                body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                if self.path == "/fake":
                    vars(fake).update({k: v for k, v in body.items() if k in ("mode", "delay")})
                    return self.reply(200, {"mode": fake.mode, "delay": fake.delay})
                if fake.mode == "error":
                    return self.reply(500, {"error": {"message": "broken on purpose"}})
                if self.path.endswith("/embeddings"):
                    return self.reply(200, {"data": [{"index": n, "embedding": words_to_vector(text)} for n, text in enumerate(body["input"])]})
                self.chat(body)

            def chat(self, body):
                messages = body["messages"]
                who = next((role for start, role in ROLES.items() if messages[0]["content"].startswith(start)), "chat")
                fake.asked.append(who)
                fake.requests.append({"who": who, "messages": messages, "model": body["model"], "trace": self.headers.get("traceparent", "")})
                time.sleep(fake.delay)
                if who in fake.hold or fake.mode == "hang":
                    fake.free.wait(60)
                say = fake.says[who](messages) if callable(fake.says[who]) else fake.says[who]
                calls = [] if isinstance(say, str) else [{"id": f"c{n}", "type": "function", "function": {"name": name, "arguments": json.dumps(arguments)}}
                                                         for n, (name, arguments) in enumerate(say)]
                usage = {"prompt_tokens": 100, "completion_tokens": 10}
                if not body.get("stream"):
                    message = {"role": "assistant", "content": "" if calls else say, **({"tool_calls": calls} if calls else {})}
                    return self.reply(200, {"choices": [{"message": message, "finish_reason": "tool_calls" if calls else "stop"}], "usage": usage})
                self.send_response(200)
                self.send_header("Content-Type", "text/event-stream")
                self.end_headers()
                pieces = [{"choices": [{"delta": {"content": word}}]} for word in re.findall(r"\S+\s*", say)]
                for data in [*pieces, {"choices": [{"delta": {}, "finish_reason": "stop"}]}, {"choices": [], "usage": usage}]:
                    self.wfile.write(f"data: {json.dumps(data)}\n\n".encode())
                    time.sleep(fake.delay / 10)
                self.wfile.write(b"data: [DONE]\n\n")

        class Server(ThreadingHTTPServer):
            def handle_error(self, *_):
                pass  # a client that was killed or went away is normal here

        self.server = Server((host, port), Handler)
        self.base = f"http://{host}:{self.server.server_port}/v1"
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()

    def release(self):
        self.hold.clear()
        self.free.set()

    def close(self):
        self.release()
        self.server.shutdown()
        self.server.server_close()
