"""Milestone 1: one honest measurement."""
import pytest
from fake_server import FakeServer
from helpers import target

from localbench.client import RequestFailed, ask


def test_answer_without_thinking():
    with FakeServer(answers={"17*23": "391"}) as server:
        answer = ask(target(server.base), "What is 17*23?", 50)
    assert (answer.text, answer.finish, answer.read, answer.written) == ("391", "stop", 3, 2)


def test_time_to_first_token():
    with FakeServer(wait=0.2, gap=0.02) as server:
        answer = ask(target(server.base), "hello", 50)
    assert 0.19 < answer.ttft < 0.35, "TTFT is the time from the request to the first piece with text"
    assert answer.seconds > answer.ttft


def test_speed_counts_tokens_not_pieces():
    with FakeServer(gap=0.02, pieces=10, tokens=4) as server:
        answer = ask(target(server.base), "hello", 50)
    assert answer.written == 44
    assert 100 < answer.write_speed < 230, "43 tokens in about 0.2 s. Use usage.completion_tokens, not the number of pieces"


def test_request_body():
    with FakeServer() as server:
        ask(target(server.base, options={"reasoning_effort": "low"}), "hello", 77)
    body = server.requests[0]
    assert (body["model"], body["max_tokens"], body["reasoning_effort"], body["stream"]) == ("fake", 77, "low", True)
    assert body["stream_options"] == {"include_usage": True}, "without this, many servers send no token counts"


def test_key_comes_from_the_environment(monkeypatch):
    monkeypatch.setenv("TEST_KEY", "secret")
    with FakeServer() as server:
        ask(target(server.base, key_env="TEST_KEY"), "hello", 5)
        ask(target(server.base), "hello", 5)
    assert server.keys == ["Bearer secret", None]


@pytest.mark.parametrize("trouble", ["500", "cut"])
def test_server_trouble(trouble):
    with FakeServer(trouble=[trouble]) as server, pytest.raises(RequestFailed):
        ask(target(server.base), "hello", 50)


def test_no_server():
    with pytest.raises(RequestFailed):
        ask(target("http://127.0.0.1:9/v1"), "hello", 5, timeout=2)
