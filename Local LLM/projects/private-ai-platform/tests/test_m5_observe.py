"""Milestone 5: numbers, traces and logs of the complete platform, and a load test."""
import argparse
import asyncio
import json
import re
import sys
from pathlib import Path

import httpx
import pytest
from test_m4_worker import order

ROOT = Path(__file__).parent.parent
sys.path.append(str(ROOT / "tools"))


def test_one_job_is_one_trace(platform, worker, fake):
    job = order(platform)
    worker.run_once()
    traces = [r["trace"].split("-") for r in fake.requests]
    assert len(traces) == 5 and {t[1] for t in traces} == {job}, "the id of the job is the id of its trace, so you find it at once"
    assert len({t[2] for t in traces}) == 5, "every call is its own step"


def test_a_silent_worker_is_visible(platform, jobs):
    assert jobs.longest_silence() == 0
    job = order(platform)
    with jobs.change() as db:
        db.execute("UPDATE jobs SET changed = changed - 1000")
    assert 999 < jobs.longest_silence() < 1010 and jobs.count("queued") == 1
    jobs.claim()
    assert jobs.longest_silence() < 5, "the worker did something"
    jobs.finish({"id": job}, "waiting", {}, "digest")
    assert jobs.longest_silence() == 0, "a job that waits for a person is not the fault of the worker"
    order(platform), order(platform)
    with jobs.change() as db:
        db.execute("UPDATE jobs SET changed = changed - 1000")
    jobs.claim()
    assert jobs.longest_silence() < 5, "a long line is no reason to wake somebody up, if the worker works"


def test_the_log_has_no_texts_and_no_keys(platform, worker, caplog):
    platform.post("anna.ipad", "/api/ask", {"question": "What do the salaries say about Ben?"})
    order(platform)
    worker.run_once()
    log = "\n".join(record.getMessage() for record in caplog.records)
    assert "people/salaries.md" in log, "you must be able to answer: who got which document?"
    assert not re.search(r"sk-|61400|earn", log)


def test_alarms_use_numbers_that_exist():
    source = "".join(p.read_text() for p in (ROOT / "private_ai").rglob("*.py"))
    alerts = (ROOT / "deploy" / "alerts.yml").read_text()
    names = set(re.findall(r"\b((?:gateway|platform)_[a-z_]+)", alerts))
    assert "platform_worker_silence_seconds" in names
    for name in names:
        assert re.sub(r"_(bucket|count|sum)$", "", name) in source, f"no program writes {name}"


@pytest.mark.parametrize("status, first, complete, expected", [
    (200, 0.5, True, "good"), (200, 2.5, True, "bad"), (200, 0.5, False, "bad"), (200, None, True, "bad"),
    (503, 0.1, False, "shed"), (503, 5.0, False, "bad"), (429, 0.1, False, "shed"), (502, 0.1, False, "bad"), (0, None, False, "bad")])
def test_load_verdict(status, first, complete, expected):
    from load import verdict
    assert verdict(status, first, complete, 2.0) == expected


def test_load_percentile():
    from load import percentile
    assert percentile([5, 1, 2, 3, 4], 0.5) == 3 and percentile(list(range(1, 101)), 0.95) == 95 and percentile([7], 0.95) == 7


@pytest.mark.parametrize("field", ["content", "reasoning_content", "reasoning"])
def test_load_sees_the_first_token(field):
    """oMLX sends thoughts as reasoning_content, vLLM as reasoning."""
    import load
    text = f'data: {{"choices": [{{"delta": {{"{field}": "Hm"}}}}]}}\n\ndata: [DONE]\n\n'
    results, a = [], argparse.Namespace(url="http://x", tokens=1, prompt="?", no_thinking=False, first=2.0)

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(lambda request: httpx.Response(200, text=text))) as client:
            await load.one(client, a, 0, results)

    asyncio.run(run())
    assert results[0]["kind"] == "good"


def test_metrics_in_json_log(platform):
    platform.post("anna.ipad", "/v1/chat/completions", {"model": "main", "messages": [{"role": "user", "content": "hi"}]})
    record = platform.records[-1]
    assert (record.key, record.model, record.upstream, record.counted) == ("anna.ipad", "main", "people", True)
    assert json.dumps(record.steps)
