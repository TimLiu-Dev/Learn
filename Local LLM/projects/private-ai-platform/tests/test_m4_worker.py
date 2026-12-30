"""Milestone 4: the team works for the platform. It asks before it publishes, and a kill costs only the unfinished step."""
import json
import os
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path

import pytest
from agent_team.budget import Trace
from conftest import JOBS_KEY
from private_ai.access import copy_for
from private_ai.worker import Worker

QUESTION = "How many euros does Ben earn per year?"


def order(platform, device="anna.ipad", publish=False, question=QUESTION):
    return platform.post(device, "/api/jobs", {"question": question, "publish": publish}, headers={"Idempotency-Key": os.urandom(8).hex()}).json()["id"]


def look(platform, job, device="anna.ipad"):
    return platform.get(device, f"/api/jobs/{job}").json()


def decide(platform, job, text):
    return platform.post("anna.ipad", f"/api/jobs/{job['id']}/answer", {"answer": text, "digest": job["digest"]})


def test_copy(config, tmp_path):
    copy = copy_for("ben", config.documents, tmp_path / "work" / "1")
    assert sorted(p.name for p in copy.rglob("*") if p.is_file()) == ["billing.md", "mail.md"]
    (config.documents / "services" / "billing.md").write_text("changed")
    assert "Harbor" in (copy_for("ben", config.documents, copy) / "services" / "billing.md").read_text(), "a job sees the same text before and after a crash"


def test_a_report(platform, worker, config, fake):
    job = order(platform)
    assert worker.run_once() and not worker.run_once()
    done = look(platform, job)
    assert done["status"] == "done" and "61400" in done["result"]["report"] and done["steps"][-1] == "save"
    assert not config.published.exists(), "a private report needs no question and is not public"
    assert not list((config.data / "work").iterdir()), "the copies of the documents are deleted"
    assert {r["model"] for r in fake.requests} == {"real-team"}


def test_the_team_has_the_rights_of_the_person(platform, worker, fake):
    job = order(platform, "ben.mac")
    worker.run_once()
    assert look(platform, job, "ben.mac")["status"] == "done"
    sent = json.dumps([r["messages"] for r in fake.requests])
    assert "services/billing.md" in sent and "people/" not in sent and "61400" not in sent


def test_yes(platform, worker, config, fake):
    job = order(platform, publish=True)
    worker.run_once()
    waiting = look(platform, job)
    assert waiting["status"] == "waiting" and "61400" in waiting["result"]["text"] and not config.published.exists()
    assert decide(platform, waiting, "yes").status_code == 200
    worker.run_once()
    assert look(platform, job)["status"] == "done" and "61400" in (config.published / f"{job}.md").read_text()
    assert fake.asked.count("writer") == 1


def test_no(platform, worker, config):
    job = order(platform, publish=True)
    worker.run_once()
    decide(platform, look(platform, job), "no")
    worker.run_once()
    assert look(platform, job)["status"] == "refused" and not config.published.exists()


def test_a_wish_needs_a_new_decision(platform, worker, config, fake):
    job = order(platform, publish=True)
    worker.run_once()
    old = look(platform, job)
    decide(platform, old, "shorter please")
    fake.says["writer"] = "# Short\n\nANSWER: 42"
    worker.run_once()
    new = look(platform, job)
    assert new["status"] == "waiting" and new["digest"] != old["digest"] and "shorter please" in fake.requests[-2]["messages"][1]["content"]
    assert decide(platform, old, "yes").status_code == 409, "a second open page still shows the old text"
    assert not config.published.exists()


def test_kill(platform, config, folder, fake):
    """kill -9 while the writer works. The next worker continues, and finished steps do not run again."""
    def start():
        return subprocess.Popen([sys.executable, "-m", "private_ai", "--config", folder / "platform.toml", "worker"], cwd=Path(__file__).parent.parent,
                                env={**os.environ, "PLATFORM_JOBS_KEY": JOBS_KEY}, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    def until(ready):
        end = time.monotonic() + 30
        while not ready():
            assert time.monotonic() < end, "this never happened"
            time.sleep(0.05)

    fake.hold.add("writer")
    job, first = order(platform), start()
    try:
        until(lambda: "writer" in fake.asked)
    finally:
        first.send_signal(signal.SIGKILL)
        first.wait()
    before = len(fake.asked)
    assert look(platform, job)["status"] == "running", "nobody could tell the board"
    fake.release()
    second = start()
    try:
        until(lambda: look(platform, job)["status"] == "done")
    finally:
        second.kill()
        second.wait()
    assert fake.asked[before:] == ["writer", "checker"], "the plan and the search must not run again"
    assert len({row["process"] for row in Trace(config.data / "runs" / f"{job}.jsonl").rows()}) == 2


@pytest.mark.parametrize("publish, answer", [(False, None), (True, None), (True, "yes"), (True, "no"), (True, "shorter")])
def test_kill_between_the_team_and_the_board(platform, worker, jobs, fake, publish, answer):
    """The team has saved its step, but the kill came before finish(). The next worker must see it on the disk of the team."""
    job = order(platform, publish=publish)
    if answer:
        worker.run_once()
        decide(platform, look(platform, job), answer)
    row = jobs.claim()
    status, _, asked = worker.step(row, worker.config.data / "work" / job)  # and no finish()
    jobs.recover()
    calls = len(fake.asked)
    worker.run_once()
    after = look(platform, job)
    assert (after["status"], after["digest"]) == (status, asked), "the same end as without the kill"
    assert len(fake.asked) == calls, "and no model call for it"


def test_only_one_worker(worker, config):
    with pytest.raises(BlockingIOError):
        Worker(config, JOBS_KEY)


def test_the_model_is_away(platform, worker, jobs, fake, monkeypatch):
    monkeypatch.setattr("agent_team.budget.PAUSE", 0)
    fake.mode = "error"
    job = order(platform)
    worker.run_once()
    assert look(platform, job)["status"] == "queued" and not worker.run_once(), "the job waits, it is not lost"
    fake.mode = "ok"
    for breaker in platform.app.state.gateway.breakers.values():
        breaker.success()
    with jobs.change() as db:
        db.execute("UPDATE jobs SET not_before = 0")
    worker.run_once()
    assert look(platform, job)["status"] == "done"


def test_a_right_ends_while_the_job_waits(platform, worker, config):
    job = order(platform, publish=True)
    worker.run_once()
    (config.documents / "access.json").write_text('{"services/": ["*"]}')
    decide(platform, look(platform, job), "yes")
    worker.run_once()
    assert look(platform, job)["status"] == "failed" and not config.published.exists()


def test_a_right_ends_while_the_team_works(platform, worker, config, fake):
    fake.hold.add("writer")
    job = order(platform)
    thread = threading.Thread(target=worker.run_once)
    thread.start()
    while "writer" not in fake.asked:
        time.sleep(0.01)
    (config.documents / "access.json").write_text('{"services/": ["*"]}')
    fake.release()
    thread.join()
    after = look(platform, job)
    assert after["status"] == "failed" and "61400" not in json.dumps(after), "the report was finished after the right had ended"
