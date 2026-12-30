"""Checks for my_llm.py. They start a small false server, so no model is needed.

    python test_my_llm.py                      your code
    ANSWER=solution python test_my_llm.py      the answer
"""
import json
import os
import sys
import threading
import time
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / os.environ.get("ANSWER", "")))
import my_llm
from my_llm import LLMError, chat, stream, with_retry


def event(delta=None, finish=None, **extra):
    choices = [] if delta is None else [{"index": 0, "delta": delta, "finish_reason": finish}]
    return f"data: {json.dumps({'choices': choices, **extra}, ensure_ascii=False)}\n\n".encode()


ANSWER = {"choices": [{"message": {"role": "assistant", "content": "51", "reasoning_content": "17*3"}, "finish_reason": "stop"}], "usage": {"completion_tokens": 21}}
CUT = {"choices": [{"message": {"role": "assistant", "reasoning_content": "The user asks"}, "finish_reason": "length"}], "usage": {}}
GOOD = [b": keep-alive\n\n", event({"role": "assistant", "content": ""}), event({"reasoning_content": "Hm"}), event({"content": "Grü"}), event({"content": "ße"}),
        event({}, "stop"), event(usage={"completion_tokens": 9}), b"data: [DONE]\n\n"]
CASES = {  # name of the case (sent as `model`): status, body
    "answer": (200, [json.dumps(ANSWER).encode()]),
    "cut": (200, [json.dumps(CUT).encode()]),
    "late-error": (200, [b"   ", json.dumps({"error": {"message": "not enough memory"}}).encode()]),
    "silent": (200, [b"   ", 3, json.dumps(ANSWER).encode()]),
    "bad-request": (422, [b'{"error": {"message": "messages: should be a list"}}']),
    "busy": (503, [b'{"error": {"message": "the queue is full"}}']),
    "stream": (200, GOOD),
    "stream-error": (200, [event({"content": "Hal"}), event(error={"message": "not enough memory"}), b"data: [DONE]\n\n"]),
    "stream-broken": (200, [event({"content": "Hal"})]),
    "stream-silent": (200, [event({"content": "Hal"}), 3, event({}, "stop")]),
}


class FalseServer(BaseHTTPRequestHandler):
    seen = []

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        FalseServer.seen.append(body)
        status, pieces = CASES[body["model"]]
        self.send_response(status)
        self.end_headers()
        try:
            for piece in pieces:
                if isinstance(piece, int):
                    time.sleep(piece)
                else:
                    self.wfile.write(piece)
                    self.wfile.flush()
        except OSError:
            pass  # the client went away

    def log_message(self, *args):
        pass


USER = [{"role": "user", "content": "17*3?"}]


class TestClient(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = ThreadingHTTPServer(("127.0.0.1", 0), FalseServer)
        threading.Thread(target=cls.server.serve_forever, daemon=True).start()
        my_llm.BASE = f"http://127.0.0.1:{cls.server.server_port}/v1"

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()

    def use(self, case):
        my_llm.MODEL = case

    def test_chat(self):
        self.use("answer")
        reply = chat(USER, temperature=0)
        self.assertEqual((reply.text, reply.thinking, reply.finish, reply.usage), ("51", "17*3", "stop", {"completion_tokens": 21}))
        self.assertEqual(FalseServer.seen[-1]["temperature"], 0, "options must go into the request")

    def test_chat_cut(self):
        self.use("cut")
        reply = chat(USER)
        self.assertEqual((reply.text, reply.finish), ("", "length"), "a missing content is an empty text, not a crash and not None")

    def test_chat_error_with_status_200(self):
        self.use("late-error")
        with self.assertRaisesRegex(LLMError, "memory"):
            chat(USER)

    def test_chat_silent(self):
        self.use("silent")
        with self.assertRaises(LLMError) as caught:
            chat(USER, timeout=1)
        self.assertTrue(caught.exception.retry)

    def test_stream(self):
        self.use("stream")
        events = list(stream(USER))
        self.assertEqual(events[:-1], [("thinking", "Hm"), ("text", "Grü"), ("text", "ße")])
        kind, reply = events[-1]
        self.assertEqual((kind, reply.text, reply.finish, reply.usage), ("end", "Grüße", "stop", {"completion_tokens": 9}))
        self.assertTrue(FalseServer.seen[-1]["stream_options"]["include_usage"])

    def test_stream_error_event(self):
        self.use("stream-error")
        with self.assertRaisesRegex(LLMError, "memory"):
            list(stream(USER))

    def test_stream_broken(self):
        self.use("stream-broken")
        with self.assertRaises(LLMError, msg="no finish reason means that the answer is not complete"):
            list(stream(USER))

    def test_stream_silent(self):
        self.use("stream-silent")
        with self.assertRaises(LLMError):
            list(stream(USER, timeout=1))

    def test_retry(self):
        waits, results = [], [LLMError("busy", retry=True), LLMError("busy", retry=True), "done"]

        def call():
            result = results.pop(0)
            if isinstance(result, Exception):
                raise result
            return result

        self.assertEqual(with_retry(call, tries=3, sleep=waits.append), "done")
        self.assertEqual(waits, [1, 2])

    def test_retry_gives_up(self):
        self.use("busy")
        waits, before = [], len(FalseServer.seen)
        with self.assertRaises(LLMError):
            with_retry(lambda: chat(USER), tries=3, sleep=waits.append)
        self.assertEqual((len(FalseServer.seen) - before, waits), (3, [1, 2]), "three requests, two waits")

    def test_no_retry_for_a_bad_request(self):
        self.use("bad-request")
        waits, before = [], len(FalseServer.seen)
        with self.assertRaises(LLMError):
            with_retry(lambda: chat(USER), tries=3, sleep=waits.append)
        self.assertEqual((len(FalseServer.seen) - before, waits), (1, []))


if __name__ == "__main__":
    unittest.main()
