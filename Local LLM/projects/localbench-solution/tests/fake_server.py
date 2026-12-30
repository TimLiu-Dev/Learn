"""A model server without a model. The tests use it, so they need no GPU and always give the same result.

    with FakeServer(answers={"17*23": "391"}) as server:
        server.base        "http://127.0.0.1:<port>/v1"
        server.requests    every request body that arrived

wait     seconds before the first token
gap      seconds between two pieces
pieces   number of pieces of the default answer
tokens   tokens in every piece (real servers often send several)
trouble  list of problems for the next requests: "500", "cut" or None
"""
import json
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class FakeServer:
    def __init__(self, answers=None, wait=0.0, gap=0.0, pieces=5, tokens=1, trouble=(), status=None):
        self.answers, self.wait, self.gap, self.pieces, self.tokens = answers or {}, wait, gap, pieces, tokens
        self.trouble, self.status, self.requests, self.keys = list(trouble), status, [], []
        fake = self

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *args):
                pass

            def send_json(self, data, code=200):
                body = json.dumps(data).encode()
                self.send_response(code)
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)

            def do_GET(self):
                if self.path == "/v1/models":
                    self.send_json({"data": [{"id": "fake"}, {"id": "fake-2"}]})
                elif self.path == "/api/status" and fake.status:
                    self.send_json(fake.status)
                else:
                    self.send_json({"detail": "Not Found"}, 404)

            def do_POST(self):
                body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                fake.requests.append(body)
                fake.keys.append(self.headers.get("Authorization"))
                trouble = fake.trouble.pop(0) if fake.trouble else None
                if trouble == "500":
                    return self.send_json({"error": "out of memory"}, 500)
                self.send_response(200)
                self.end_headers()
                prompt = body["messages"][-1]["content"]
                text = next((answer for part, answer in fake.answers.items() if part in prompt), None)
                pieces = [text] if text is not None else ["word "] * fake.pieces
                time.sleep(fake.wait)
                self.event({"choices": [{"delta": {"role": "assistant", "content": ""}}]})  # real servers send this too: it is not a token
                self.event({"choices": [{"delta": {"reasoning_content": "Hmm. "}}]})
                for piece in pieces:
                    time.sleep(fake.gap)
                    self.event({"choices": [{"delta": {"content": piece}}]})
                    if trouble == "cut":
                        return
                self.event({"choices": [{"delta": {}, "finish_reason": "stop"}]})
                self.event({"choices": [], "usage": {"prompt_tokens": len(prompt.split()), "completion_tokens": (len(pieces) + 1) * fake.tokens}})
                self.wfile.write(b"data: [DONE]\n\n")

            def event(self, data):
                self.wfile.write(b"data: " + json.dumps(data).encode() + b"\n\n")
                self.wfile.flush()

        self.server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        self.base = f"http://127.0.0.1:{self.server.server_port}/v1"

    def __enter__(self):
        threading.Thread(target=self.server.serve_forever, args=(0.02,), daemon=True).start()
        return self

    def __exit__(self, *error):
        self.server.shutdown()
        self.server.server_close()
