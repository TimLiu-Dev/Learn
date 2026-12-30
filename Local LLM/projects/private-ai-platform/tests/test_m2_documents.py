"""Milestone 2: answers from documents, with the rights of the person who asks."""
import json
import threading
from concurrent.futures import ThreadPoolExecutor

import pytest
from conftest import SECRET

QUESTION = {"question": "What do the salaries say: how many euros does Ben earn per year?"}


def test_filter_before_the_ranking(platform):
    """If you filter after the search, ben gets one passage less, and can guess that there is a hidden one."""
    assert platform.documents.search(QUESTION["question"], "anna", k=1)[0]["source"] == "people/salaries.md"
    found = platform.documents.search(QUESTION["question"], "ben", k=2)
    assert {p["source"] for p in found} == {"services/billing.md", "services/mail.md"}


def test_two_people_ask_the_same(platform, fake):
    anna = platform.post("anna.ipad", "/api/ask", QUESTION).json()
    assert SECRET in anna["answer"] and anna["problems"] == [] and anna["sources"][0]["id"].startswith("people/salaries.md")
    before = len(fake.requests)
    ben = platform.post("ben.mac", "/api/ask", QUESTION)
    assert ben.status_code == 200 and "people" not in ben.text and "61400" not in ben.text
    sent = json.dumps(fake.requests[before:])
    assert "61400" not in sent and "people/" not in sent, "the model must not see what the person may not see. Then no trick can get it out"


def test_a_right_ends_at_once(platform, config):
    platform.post("anna.ipad", "/api/ask", QUESTION)
    (config.documents / "access.json").write_text('{"services/": ["*"]}')
    reply = platform.post("anna.ipad", "/api/ask", QUESTION)
    assert reply.status_code == 200 and "61400" not in reply.text, "no restart and no new index"


def test_a_link_opens_no_door(platform, config, folder, fake):
    """The index reads every file. The rights must close links and hidden files, also for the search."""
    (folder / "outside.md").write_text("# Outside\n\nzebra 777")
    (config.documents / "services" / "link.md").symlink_to(folder / "outside.md")
    (config.documents / "services" / "pay.md").symlink_to(config.documents / "people" / "salaries.md")
    (config.documents / "services" / ".hidden.md").write_text("# Hidden\n\nzebra 888")
    platform.documents.index()
    reply = platform.post("ben.mac", "/api/ask", {"question": "zebra: how many euros does Ben earn per year?"})
    assert reply.status_code == 200
    sent = json.dumps(fake.requests)
    assert "777" not in sent and "888" not in sent and "61400" not in sent


def test_a_search_during_a_new_index(platform, config):
    """The index of Lesson 23 opens everything without access.json. No search may see this state."""
    (config.documents / "access.json").unlink()
    documents, busy = platform.documents, threading.Event()
    documents.thread.submit(busy.wait)  # so that the search and the new index wait in the line behind it
    with ThreadPoolExecutor(2) as pool:
        first = pool.submit(documents.search, QUESTION["question"], "ben")
        while documents.thread._work_queue.qsize() < 1:
            pass
        second = pool.submit(documents.index)
        while documents.thread._work_queue.qsize() < 2:
            pass
        busy.set()
        first.result(), second.result()
    assert documents.search(QUESTION["question"], "ben") == []


def test_a_wrong_quote_is_reported(platform, fake):
    fake.says["documents"] = json.dumps({"found": True, "sources": [{"passage": 1, "quote": "Billing is free"}], "answer": "Free."})
    assert platform.post("ben.mac", "/api/ask", {"question": "What does billing cost?"}).json()["problems"]


def test_an_invented_number_is_reported(platform, fake):
    fake.says["documents"] = json.dumps({"found": True, "sources": [{"passage": 1, "quote": "The timeout of billing is 4000 ms"}], "answer": "In 2027 it is 4000 ms."})
    ask = {"question": "What is the billing timeout in 2027?"}
    assert platform.post("ben.mac", "/api/ask", ask).json()["problems"] == [], "a year from the question needs no source"
    assert platform.post("ben.mac", "/api/ask", {"question": "What is the billing timeout?"}).json()["problems"] == ["number without a source: 2027"]


def test_the_limits_of_the_person_count(platform):
    assert platform.post("slow.mac", "/api/ask", QUESTION).status_code == 200
    reply = platform.post("slow.mac", "/api/ask", QUESTION)
    assert reply.status_code == 429 and "Too many requests" in reply.json()["error"]["message"]


@pytest.mark.parametrize("says", ["no JSON", '{"found": true}'])
def test_a_confused_model(platform, fake, says):
    fake.says["documents"] = says
    assert platform.post("ben.mac", "/api/ask", QUESTION).status_code == 502


@pytest.mark.parametrize("status, data, expected", [(400, {"error": "The prompt is too long."}, 400), (200, {"choices": []}, 502)])
def test_a_strange_answer_of_the_model_server(platform, fake, monkeypatch, status, data, expected):
    monkeypatch.setattr(fake.server.RequestHandlerClass, "chat", lambda handler, body: handler.reply(status, data))
    reply = platform.post("ben.mac", "/api/ask", QUESTION)
    assert reply.status_code == expected and reply.json()["error"]["message"], "a sentence for the person, not an internal error"
