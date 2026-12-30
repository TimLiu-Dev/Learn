"""Milestone 3: a board for long jobs. No model is needed here."""
from concurrent.futures import ThreadPoolExecutor

import pytest
from private_ai.jobs import Jobs, Problem

NEW = {"question": "Who owns billing?"}


def key(text):
    return {"headers": {"Idempotency-Key": text}}


def wait_for(jobs, digest="d1"):
    """What the worker does, without a team."""
    job = jobs.claim()
    jobs.finish(job, "waiting", {"text": "Report 1"}, digest)
    return job


def test_the_same_request_twice(platform):
    first, second = (platform.post("anna.ipad", "/api/jobs", NEW, **key("double-click")) for _ in range(2))
    assert (first.status_code, second.status_code) == (202, 200)
    assert first.json()["id"] == second.json()["id"] and len(platform.get("anna.ipad", "/api/jobs").json()) == 1


def test_a_key_belongs_to_one_request(platform):
    platform.post("anna.ipad", "/api/jobs", NEW, **key("double-click"))
    assert platform.post("anna.ipad", "/api/jobs", {**NEW, "publish": True}, **key("double-click")).status_code == 422
    assert platform.post("anna.ipad", "/api/jobs", NEW).status_code == 422, "without a key, the client cannot repeat safely"
    assert platform.post("ben.mac", "/api/jobs", NEW, **key("double-click")).status_code == 202, "another person, another job"


def test_twenty_at_the_same_moment(jobs):
    with ThreadPoolExecutor(20) as pool:
        results = list(pool.map(lambda _: jobs.create("anna", "same-key", "?", False), range(20)))
    assert len({job["id"] for job, _ in results}) == 1 and sum(new for _, new in results) == 1


def test_jobs_are_private(platform, jobs):
    job = platform.post("anna.ipad", "/api/jobs", NEW, **key("12345678")).json()
    wait_for(jobs)
    assert platform.get("anna.mac", f"/api/jobs/{job['id']}").json()["status"] == "waiting", "all devices of anna see it"
    assert platform.get("ben.mac", "/api/jobs").json() == []
    invented = platform.get("ben.mac", "/api/jobs/0123")
    foreign = platform.get("ben.mac", f"/api/jobs/{job['id']}")
    assert (foreign.status_code, foreign.text) == (invented.status_code, invented.text) == (404, invented.text), "403 would say that the job exists"
    assert platform.post("ben.mac", f"/api/jobs/{job['id']}/answer", {"answer": "yes", "digest": "d1"}).status_code == 404


def test_not_too_many(jobs):
    for n in range(3):
        jobs.create("anna", f"key-{n}", "?", False)
    with pytest.raises(Problem) as problem:
        jobs.create("anna", "key-4", "?", False)
    assert problem.value.status == 429
    assert jobs.create("anna", "key-0", "?", False)[1] is False, "a repeated request still finds its job"
    jobs.create("ben", "key-1", "?", False)


def test_each_job_goes_to_one_worker(jobs):
    ids = [jobs.create("anna", f"key-{n}", "?", False)[0]["id"] for n in range(3)]
    with ThreadPoolExecutor(6) as pool:
        claimed = [job["id"] for job in pool.map(lambda _: jobs.claim(), range(6)) if job]
    assert sorted(claimed) == sorted(ids), "each job exactly once"


def test_a_decision_is_for_one_text(jobs):
    jobs.create("anna", "key-1", "?", True)
    job = wait_for(jobs, "digest of the new text")
    with pytest.raises(Problem) as problem:
        jobs.answer("anna", job["id"], "yes", "digest of the old text")
    assert problem.value.status == 409 and jobs.get("anna", job["id"])["status"] == "waiting"
    jobs.answer("anna", job["id"], "yes", "digest of the new text")
    with pytest.raises(Problem):
        jobs.answer("anna", job["id"], "no", "digest of the new text")
    assert jobs.claim()["answer"] == "yes"


def test_after_a_crash(config, jobs):
    job = jobs.create("anna", "key-1", "?", False)[0]
    jobs.claim()
    again = Jobs(config.data / "jobs.sqlite")
    assert again.claim() is None and again.recover() == 1 and again.claim()["id"] == job["id"]


def test_later(jobs):
    jobs.create("anna", "key-1", "?", False)
    job = jobs.claim()
    assert jobs.later(job) and jobs.claim() is None, "not at once: the model needs time"
    assert not jobs.later({**job, "tries": 4}), "the fifth try was the last one"
