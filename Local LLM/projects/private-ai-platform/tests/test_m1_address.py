"""Milestone 1: one address, one key for each device, one place for the rights."""
import threading
import time

import httpx
import pytest
from private_ai.access import allowed
from private_ai.app import person_of

HELLO = {"model": "main", "messages": [{"role": "user", "content": "hello"}]}
PATHS = [("GET", "/v1/models"), ("POST", "/v1/chat/completions"), ("GET", "/api/me"), ("POST", "/api/ask"), ("GET", "/api/jobs"), ("POST", "/api/jobs"),
         ("GET", "/api/jobs/x"), ("POST", "/api/jobs/x/answer")]


def test_chat_streams_through_the_gateway(platform, fake):
    reply = platform.post("anna.ipad", "/v1/chat/completions", {**HELLO, "stream": True})
    assert reply.status_code == 200 and reply.text.endswith("data: [DONE]\n\n")
    assert fake.requests[-1]["model"] == "real-main", "only platform.toml knows the real model name"


@pytest.mark.parametrize("method, path", PATHS)
def test_no_key_no_answer(config, method, path, platform):
    body = {"question": "?", "answer": "yes", "digest": "x"} if method == "POST" else None
    for headers in ({}, {"Authorization": "Bearer sk-wrong"}):
        reply = httpx.request(method, config.address + path, headers={**headers, "Idempotency-Key": "12345678"}, json=body)
        assert reply.status_code == 401, f"{method} {path} answered {reply.status_code}"


def test_a_device_belongs_to_a_person(platform):
    assert platform.get("anna.ipad", "/api/me").json() == platform.get("anna.mac", "/api/me").json()
    assert platform.get("anna.mac", "/api/me").json()["user"] == "anna"
    assert person_of("anna.smith.ipad") == "anna.smith", "another person must not get the rights of anna"


def test_allowed(config, folder):
    (folder / "outside.md").write_text("outside")
    (config.documents / "services" / "link.md").symlink_to(folder / "outside.md")
    (config.documents / "services" / "pay.md").symlink_to(config.documents / "people" / "salaries.md")
    (config.documents / "services" / ".hidden.md").write_text("hidden")
    assert allowed(config.documents, "ben") == {"services/billing.md", "services/mail.md"}, "no rule means closed, and access.json is not a document"
    assert allowed(config.documents, "anna") == allowed(config.documents, "ben") | {"people/salaries.md"}


def test_without_rules_everything_is_closed(config):
    (config.documents / "access.json").unlink()
    assert allowed(config.documents, "anna") == set()


def test_people_cannot_take_the_places_of_the_team(platform):
    assert platform.post("anna.ipad", "/v1/chat/completions", {**HELLO, "model": "team"}).status_code == 404


def test_a_busy_team_does_not_stop_the_chat(platform, fake):
    fake.hold.add("worker")
    slow = {"model": "team", "messages": [{"role": "system", "content": "You are a search worker."}, {"role": "user", "content": "Goal: x"}]}
    threads = [threading.Thread(target=platform.post, args=("jobs", "/v1/chat/completions", slow)) for _ in range(2)]
    for thread in threads:
        thread.start()
    while fake.asked.count("worker") < 2:
        time.sleep(0.01)
    assert platform.post("jobs", "/v1/chat/completions", slow).status_code == 503, "the team has two places"
    assert platform.post("ben.mac", "/v1/chat/completions", HELLO).status_code == 200
    fake.release()
    for thread in threads:
        thread.join()


def test_the_page(platform):
    page = platform.get(None, "/")
    assert page.status_code == 200 and "default-src 'self'" in page.headers["content-security-policy"]
    assert "<form id=\"login\">" in platform.get(None, "/?name=../../platform.toml&path=/etc/passwd").text
    for path in ("/page.js", "/events.js", "/style.css"):
        assert platform.get(None, path).status_code == 200
    for path in ("/metrics", "/docs", "/openapi.json", "/platform.toml", "/../platform.toml"):
        assert platform.get("anna.ipad", path).status_code == 404, path
