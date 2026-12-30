"""Tests with fake servers on this machine. No model needed.

    python3.11 test_pool.py            your pool.py
    python3.11 test_pool.py solution   the answer
"""
import json
import os
import sys
import threading
import time
import unittest
import unittest.mock
from concurrent.futures import ThreadPoolExecutor
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
from pool import LLMError, Pool, Server


class FakeServer:
    """Answers after `delay` seconds with `status`, and remembers how many requests came at the same time."""
    def __init__(self, delay=0.05, status=200):
        self.delay, self.status, self.now, self.most, self.requests, self.checks = delay, status, 0, 0, 0, 0
        lock, outer = threading.Lock(), self

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *_): pass
            def send(self, body):
                outer.key = self.headers["Authorization"]
                data = json.dumps(body).encode()
                self.send_response(outer.status)
                self.send_header("Content-Length", str(len(data)))
                self.end_headers()
                self.wfile.write(data)
            def do_GET(self):
                outer.checks += 1
                self.send({"data": []})
            def do_POST(self):
                body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                with lock:
                    outer.now += 1; outer.requests += 1; outer.most = max(outer.most, outer.now)
                time.sleep(outer.delay)
                with lock:
                    outer.now -= 1
                self.send({"choices": [{"message": {"content": body["model"]}, "finish_reason": "stop"}], "usage": {}})

        self.http = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        self.base = f"http://127.0.0.1:{self.http.server_port}/v1"
        threading.Thread(target=self.http.serve_forever, daemon=True).start()

    def close(self):
        self.http.shutdown(); self.http.server_close()


def many(pool, count, **options):
    with ThreadPoolExecutor(count) as threads:
        return [f.result() for f in [threads.submit(pool.chat, "hi", **options) for _ in range(count)]]


class PoolTest(unittest.TestCase):
    def fake(self, **options):
        server = FakeServer(**options)
        self.addCleanup(server.close)
        return server

    def test_key(self):
        """Every server gets its own key, from the variable in key_env"""
        a, b = self.fake(), self.fake()
        with unittest.mock.patch.dict(os.environ, {"LLM_KEY": "one", "Z13_KEY": "two"}):
            Pool([Server("a", a.base, "m")]).chat("hi")
            Pool([Server("b", b.base, "m", key_env="Z13_KEY")]).chat("hi")
        self.assertEqual((a.key, b.key), ("Bearer one", "Bearer two"))

    def test_limit(self):
        """A server never gets more requests at once than its limit"""
        a = self.fake()
        self.assertEqual(len(many(Pool([Server("a", a.base, "m", limit=3)]), 12)), 12)
        self.assertEqual(a.most, 3)

    def test_both_work(self):
        """Two servers share the work"""
        a, b = self.fake(), self.fake()
        many(Pool([Server("a", a.base, "m", limit=2), Server("b", b.base, "m", limit=2)]), 12)
        self.assertGreaterEqual(min(a.requests, b.requests), 3)

    def test_size(self):
        """A small job goes to the small model, also when the large server is free"""
        a, b = self.fake(), self.fake()
        replies = many(Pool([Server("a", a.base, "big", size="large"), Server("b", b.base, "tiny", size="small")]), 4, size="small")
        self.assertEqual(({r.text for r in replies}, a.requests), ({"tiny"}, 0))

    def test_dead_server(self):
        """If one server is switched off, the other one answers"""
        a = self.fake()
        pool = Pool([Server("off", "http://127.0.0.1:9/v1", "m", limit=9), Server("a", a.base, "m", limit=2)])
        self.assertEqual({r.server for r in many(pool, 6)}, {"a"})

    def test_rests(self):
        """After an error, a server gets no requests for some time. Then a health check comes first"""
        a, b = self.fake(status=503), self.fake()
        pool = Pool([Server("a", a.base, "m", limit=9), Server("b", b.base, "m", limit=1)], rest=0.3)
        for _ in range(4):
            self.assertEqual(pool.chat("hi").server, "b")
        self.assertEqual(a.requests, 1, "the broken server got more than one request")
        time.sleep(0.35)
        a.status = 200
        self.assertEqual(pool.chat("hi").server, "a")
        self.assertEqual(a.checks, 1, "expected one GET /models before the server is used again")

    def test_all_down(self):
        """If no server is left, the caller gets an error, and quickly"""
        pool = Pool([Server("off", "http://127.0.0.1:9/v1", "m")])
        begin = time.monotonic()
        with self.assertRaises(LLMError):
            pool.chat("hi", timeout=5)
        self.assertLess(time.monotonic() - begin, 2)

    def test_wrong_request(self):
        """HTTP 400 is our mistake: no second server, and the server stays in use"""
        a, b = self.fake(status=400), self.fake()
        pool = Pool([Server("a", a.base, "m", limit=9), Server("b", b.base, "m", limit=1)])
        for _ in range(2):
            with self.assertRaises(LLMError):
                pool.chat("hi")
        self.assertEqual((a.requests, b.requests), (2, 0))

    def test_places_come_back(self):
        """A failure gives the place back"""
        a = self.fake(status=503)
        server = Server("a", a.base, "m", limit=1)
        pool = Pool([server], rest=0)
        for _ in range(3):
            with self.assertRaises(LLMError):
                pool.chat("hi", timeout=5)
        self.assertEqual(server.running, 0)


if __name__ == "__main__":
    unittest.main(argv=[a for a in sys.argv if a != "solution"], verbosity=2)
