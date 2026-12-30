"""The public side: the gateway of Lesson 45, plus documents, jobs and the page, on one address and with the same keys."""
import json
import logging
import secrets
from pathlib import Path

from fastapi import Depends, FastAPI, Header
from fastapi.responses import FileResponse, JSONResponse
from pydantic import BaseModel, Field

from agent_team.budget import Trace

from .access import allowed
from .model import Refused, through
from .parts import answer, breaker, gateway as gw  # breaker: create_app now builds the guarded gateway  # noqa: F401

log = logging.getLogger("platform")
WEB = Path(__file__).parent / "web"
PAGE = {"Content-Security-Policy": "default-src 'self'; frame-ancestors 'none'", "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"}


class Question(BaseModel):
    question: str = Field(min_length=1, max_length=2000)


class NewJob(Question):
    publish: bool = False


class Decision(BaseModel):
    answer: str = Field(min_length=1, max_length=2000)  # yes, no, or a wish
    digest: str                                         # of the text that the person saw


def person_of(key_name):
    """The key "anna.ipad" belongs to anna. Each device has its own key, so a lost iPad does not lock out the Mac.

    Only the part after the last dot is the device: "anna.smith.ipad" belongs to anna.smith, and not to anna."""
    return key_name.rpartition(".")[0] or key_name


def create(config, documents, jobs, observers):
    app = gw.create_app(config.raw, observers)
    gateway = app.state.gateway
    observers.append(gateway.after)  # the circuit breaker must see the end of each request

    def user(authorization: str = Header("")):
        """The person behind the key: gw.find_key() of Lesson 45 (it raises the error 401), then person_of().

        Every path below /api asks this first. It never trusts a name inside the request."""
        return person_of(gw.find_key(gateway.keys, authorization).name)

    def show(job):
        """What the owner of a job may see. No key, no internal counters."""
        steps = [row["name"] for row in Trace(config.data / "runs" / f"{job['id']}.jsonl").rows() if row["kind"] == "node"]
        return {**{k: job[k] for k in ("id", "status", "question", "created")}, "publish": bool(job["publish"]), "digest": job["asked"],
                "steps": steps, "result": json.loads(job["result"]) if job["result"] else None}

    @app.get("/api/me")
    def me(user: str = Depends(user)):
        return {"user": user, "documents": sorted(allowed(config.documents, user))}

    @app.post("/api/ask")
    def ask(body: Question, user: str = Depends(user), authorization: str = Header("")):
        """An answer from documents: {"found", "answer", "sources", "problems"}, with answer.ask() and answer.check() of Lesson 25.

        It is not streamed: code checks the quotes before a person reads the answer. The call goes through the gateway with the
        key of this person, so their limits count. No valid JSON after all tries (ValueError): 502."""
        passages = documents.search(body.question, user)
        chat = through(config.address, authorization.partition(" ")[2].strip(), "main", secrets.token_hex(16))  # the limits of this user count
        try:
            reply = answer.ask(body.question, passages, chat)
        except ValueError:
            raise Refused(502, "The model did not give a valid answer. Try again.") from None
        problems = answer.check(reply, passages, body.question)
        log.info(json.dumps({"event": "ask", "user": user, "passages": [p["id"] for p in passages], "problems": len(problems)}))  # ids, no texts
        return {"found": reply["found"], "answer": reply["answer"], "sources": reply["sources"], "problems": problems}

    @app.post("/api/jobs")
    def create_job(body: NewJob, user: str = Depends(user), idempotency_key: str = Header(min_length=8, max_length=100)):
        """202 for a new job, 200 if this key already has one. The body of the answer is show(job)."""
        job, new = jobs.create(user, idempotency_key, body.question, body.publish)
        return JSONResponse(show(job), 202 if new else 200)

    @app.get("/api/jobs")
    def list_jobs(user: str = Depends(user)):
        return [show(job) for job in jobs.list(user)]

    @app.get("/api/jobs/{job_id}")
    def get_job(job_id: str, user: str = Depends(user)):
        return show(jobs.get(user, job_id))

    @app.post("/api/jobs/{job_id}/answer")
    def answer_job(job_id: str, body: Decision, user: str = Depends(user)):
        """Give the decision to the board, and answer with the job as it is now."""
        jobs.answer(user, job_id, body.answer, body.digest)
        return show(jobs.get(user, job_id))

    add_page_and_errors(app)
    return app


def add_page_and_errors(app: FastAPI):
    """Finished in the starter too."""
    from .jobs import Problem

    app.exception_handler(gw.GatewayError)(lambda request, error: error.response())
    for kind in (Problem, Refused):
        app.exception_handler(kind)(lambda request, error: JSONResponse({"error": {"message": str(error)}}, error.status))
    def page(name):  # add_route and not get: FastAPI would turn arguments into query parameters, and ?name=../platform.toml would be a hole
        return lambda request: FileResponse(WEB / name, headers=PAGE)

    for path, name in {"/": "index.html", "/page.js": "page.js", "/events.js": "events.js", "/style.css": "style.css"}.items():
        app.add_route(path, page(name))
