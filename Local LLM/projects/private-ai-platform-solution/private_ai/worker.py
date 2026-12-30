"""Runs the jobs of the board with the agent team, one after another. It has its own process: it may die without harm to the chat.

There is no code for a clean stop. kill -9 is the normal way to end it, so it is always tested.
"""
import fcntl
import logging
import shutil
import time

from agent_team.config import Config as TeamConfig
from agent_team.files import digest
from agent_team.llm import LLMError
from agent_team.team import Team

from .access import allowed, copy_for
from .jobs import Jobs
from .model import through

log = logging.getLogger("worker")


def saved_state(team, run_id):
    """What the team has on the disk for this run: None if it never began, or (state, open question or None)."""
    saved = team.checkpoints.get_tuple({"configurable": {"thread_id": run_id}})
    if saved is None:
        return None
    questions = [value[0].value for _, channel, value in saved.pending_writes if channel == "__interrupt__"]
    return saved.checkpoint["channel_values"], questions[0] if questions else None


class Worker:
    def __init__(self, config, key):
        """`key` is the key of the platform itself, with the model "team"."""
        self.config, self.key = config, key
        self.lock = open(config.data / "worker.lock", "w")
        fcntl.flock(self.lock, fcntl.LOCK_EX | fcntl.LOCK_NB)  # BlockingIOError: another worker runs. The system frees it after a kill
        self.jobs = Jobs(config.data / "jobs.sqlite", config.open_jobs)
        self.jobs.recover()

    def run_once(self):
        """Take one job as far as possible. Returns False if there is nothing to do."""
        job = self.jobs.claim()
        if job is None:
            return False
        work = self.config.data / "work" / job["id"]
        try:
            status, result, asked = self.step(job, work)
        except LLMError as error:
            if self.jobs.later(job):  # the checkpoint and the copy of the documents stay
                log.warning("job %s waits for a model: %s", job["id"], error)
                return True
            status, result, asked = "failed", {"error": "No model answered, five times."}, None
        except Exception:
            log.exception("job %s", job["id"])
            status, result, asked = "failed", {"error": "Internal error. The log of the worker has the details."}, None
        self.jobs.finish(job, status, result, asked)
        if status != "waiting":
            shutil.rmtree(work, ignore_errors=True)
        log.info("job %s: %s", job["id"], status)
        return True

    def team_for(self, job, documents):
        """The team of Project 2 with the documents of this person. It asks the models through our gateway, not directly."""
        config = TeamConfig(docs=documents, output=self.config.data / "reports" / job["user"], runs=self.config.data / "runs", servers=[], **self.config.team)
        team = Team(config)
        team.chat = through(self.config.address, self.key, "team", job["id"])
        return team

    def step(self, job, work):
        """Start, answer or continue the run of this job. Returns (status, result, digest of the question or None).

        Before anything else: copy the documents of this person to `work`. If the copy has a document that the person may
        not read any more: ("failed", {"error": ...}, None).
        Then look at the disk of the team, not at our memory. So this is right after a kill at any line:
            nothing saved                                  team.start(id, question, target). Target: published/ID.md, or None for a private report
            an open question, and the answer is for it     team.answer(id, answer)
            an open question, and no answer for it         waiting. The kill came before finish()
            finished (state has "saved", or is "refused")  this state is the result. The kill came before finish()
            anything else                                  team.resume(id)
        At the end, always: team.checkpoints.conn.close()
        Then look at the rights again, as at the start: a right can end while the team works.
        Status for the board: waiting (the result is the question of the team), refused, or done (report, problems, status)."""
        documents = copy_for(job["user"], self.config.documents, work)
        copied = {p.relative_to(documents).as_posix() for p in documents.rglob("*") if p.is_file()}
        lost = "failed", {"error": "Your rights changed while the job was open. Please ask again."}, None
        if copied - allowed(self.config.documents, job["user"]):
            return lost

        team = self.team_for(job, documents)
        try:
            saved = saved_state(team, job["id"])
            if saved is None:
                target = self.config.published / f"{job['id']}.md" if job["publish"] else None
                result = team.start(job["id"], job["question"], target)
            elif (question := saved[1]) is None:
                state = saved[0]
                finished = state.get("saved") or state.get("status") == "refused"  # the kill came after the team, and before our finish()
                result = state if finished else team.resume(job["id"])
            elif job["answer"] and job["answer_to"] == digest(question["path"], question["text"]):
                result = team.answer(job["id"], job["answer"])
            else:  # the kill came after the question, and before our finish()
                result = {"status": "waiting", "question": question}
        finally:
            team.checkpoints.conn.close()
        if copied - allowed(self.config.documents, job["user"]):  # again: a right can end while the team works
            return lost

        if result["status"] == "waiting":
            question = result["question"]
            return "waiting", question, digest(question["path"], question["text"])
        return "refused" if result["status"] == "refused" else "done", {k: result.get(k) for k in ("report", "problems", "status")}, None

    def run(self):
        while True:
            if not self.run_once():
                time.sleep(1)
