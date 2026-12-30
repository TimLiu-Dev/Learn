"""The graph.

    START -> plan -> search (one for each part, at the same time) -> write -> check -+-> approve -+-> save -> END
                                                                       ^             |            +-> END   (no)
                                                                       +--- problems +            |
                                                                       +------------------ a wish +
"""
import json
import operator
import re
import sqlite3
from pathlib import Path
from typing import Annotated, TypedDict

from langgraph.checkpoint.sqlite import SqliteSaver
from langgraph.graph import END, START, StateGraph
from langgraph.types import Command, Send, interrupt

from . import prompts
from .budget import BudgetUsed, Model, Trace
from .files import Files, Refused, digest
from .loop import Limits, run_agent


class State(TypedDict, total=False):
    question: str
    target: str                                    # where the report goes: the real, complete path
    parts: list[dict]                              # the plan: [{"goal": ...}]
    found: Annotated[list[dict], operator.add]     # one dict from each worker: number, status, facts, missing, dropped
    report: str
    problems: list[str]                            # with a proof: the writer must repair them
    doubts: list[str]                              # complaints of the checker without a proof: only the reader sees them
    wish: str                                      # what the person wants to change
    round: int                                     # how often the writer wrote
    status: str                                    # done, open_problems, unchecked, budget, refused
    approved: str                                  # digest of the text that a person approved
    saved: str


def json_in(text):
    """The JSON object inside the answer of a model, or {}. Models like to write a sentence or a code fence around it."""
    raise NotImplementedError("json_in")


def with_proof(items, files):
    """Split items with "file" and "quote" into (true, false): is the quote really in the file? Spaces, line breaks and case do not matter."""
    raise NotImplementedError("with_proof")


def visible_problems(report, files):
    """What a program can see without a model: no line with ANSWER:, or a document in [brackets] that does not exist. A list of sentences."""
    raise NotImplementedError("visible_problems")


def with_notes(state):
    """The report, and below it what is still open. The reader must see it, so it belongs into the file."""
    notes = [f"Open problem: {p}" for p in state["problems"]]
    notes += [f"The checker also said, without a proof: {d}" for d in state.get("doubts", [])]
    if state["status"] == "unchecked" and not state.get("doubts"):
        notes.append("Nobody checked this report. The checker did not finish.")
    return state["report"] + ("\n\n---\n" + "\n".join(f"- {n}" for n in notes) if notes else "")


def build(config, model, files, checkpointer):
    def agent(who, system, task, tools=None, tokens=None, turns=None):
        """One agent with a new, empty context."""
        limits = Limits(turns=turns or config.turns, tokens=tokens or model.left(), seconds=config.seconds, reply_tokens=config.reply_tokens, result_chars=20_000)
        return run_agent([{"role": "system", "content": system}, {"role": "user", "content": task}], tools or {}, model.as_agent(who), limits)

    def plan(state):
        """Ask the lead (prompts.LEAD) for parts: the question, the largest number of parts, and the names of all documents.

        Keep only parts with a goal, and at most config.workers. No usable plan, or no budget: one part with the complete question.
        Return parts, and the first values of round (0), problems ([]) and wish ("")."""
        raise NotImplementedError("plan")

    def send_parts(state):
        """One Send("search", {...}) for each part, with number, goal and share. Keep some tokens for the writer and the checker."""
        raise NotImplementedError("send_parts")

    def search(job):
        """One worker with files.tools() and an empty context. It sees only its goal.

        Return {"found": [one dict]} with number, goal, status, facts (only with_proof), missing, and dropped: how many facts had a wrong quote.
        The task ends with prompts.ONLY_JSON. If the answer is still not JSON, try once more and say why.
        A worker without budget or without readable JSON is not an exception. It is a dict with another status."""
        raise NotImplementedError("search")

    def write(state):
        """One writer (prompts.WRITER) gets the question and all facts with their file names. It must also learn which worker failed and what is missing.

        If there are problems or a wish, it gets its last report and the list of repairs too.
        Return report, wish (""), round + 1 and status "done". No budget: a short report by code, that ends with ANSWER: unknown, and status "budget"."""
        raise NotImplementedError("write")

    def check(state):
        """visible_problems, and one checker (prompts.CHECKER) with the tools, the question and the report. Nothing else: its context is clean.

        Complaints with_proof become problems, the others become doubts (only their text). Return problems, doubts and status:
        open_problems, done, or unchecked if the checker did not finish or has doubts.
        If the status is already "budget", change nothing."""
        return {}  # TODO milestone 4: nobody checks anything

    def after_check(state):
        """"write" if there are problems, and rounds and tokens are left. Otherwise "approve"."""
        return "approve"  # TODO milestone 4

    def approve(state):
        """Inside the output folder: go to save. Everywhere else: ask a person with interrupt().

        state["target"] is the real path. Show it as it is and do not resolve it again: after the question, a link may lead to another place.
        Show also whether it replaces an old file, and the complete text. "yes": go to save, with approved = digest(path, text).
        "no": END with status "refused". Everything else is a wish: go to write, with round 0.
        The text is with_notes(state), so that open problems stand in the file."""
        return Command(goto="save", update={"report": with_notes(state)})  # TODO milestone 5: nobody is asked

    def save(state):
        return {"saved": files.save(state["target"], state["report"], state.get("approved", ""))}

    graph = StateGraph(State)
    for node in (plan, search, write, check, save):
        graph.add_node(node.__name__, node)
    graph.add_node("approve", approve, destinations=("save", "write", END))
    graph.add_edge(START, "plan")
    graph.add_conditional_edges("plan", send_parts, ["search"])
    graph.add_edge("search", "write")
    graph.add_edge("write", "check")
    graph.add_conditional_edges("check", after_check, ["write", "approve"])
    graph.add_edge("save", END)
    return graph.compile(checkpointer=checkpointer)


class Team:
    """Start, answer and continue runs. One id is one run: one story in the database, and one trace file."""
    def __init__(self, config):
        self.config, self.files = config, Files(config.docs, config.output)
        config.runs.mkdir(parents=True, exist_ok=True)
        self.checkpoints = SqliteSaver(sqlite3.connect(config.runs / "checkpoints.sqlite", check_same_thread=False))
        self.chat = config.chat()

    def _open(self, run_id):
        if not re.fullmatch(r"[\w-]{1,60}", run_id):
            raise ValueError("An id has only letters, digits, - and _")
        trace = Trace(self.config.runs / f"{run_id}.jsonl")
        model = Model(self.chat, trace, self.config.tokens, self.config.seconds, self.config.request)
        app = build(self.config, model, self.files, self.checkpoints)
        return app, trace, {"configurable": {"thread_id": run_id}, "recursion_limit": 40, "max_concurrency": self.config.workers}

    def _go(self, app, trace, options, step):
        # "sync": each step is on the disk before the next one begins (Lesson 35)
        for event in app.stream(step, options, stream_mode="updates", durability="sync"):
            for node in event:
                if not node.startswith("__"):
                    trace.add("node", name=node)
        saved = app.get_state(options)
        state = saved.values
        question = saved.interrupts[0].value if saved.interrupts else None
        result = {"status": "waiting" if question else state["status"], "question": question, "report": state["report"], "saved": state.get("saved"),
                  "problems": state["problems"], "tokens": trace.tokens()}
        trace.add("end", status=result["status"])
        return result

    def start(self, run_id, question, target=None):
        app, trace, options = self._open(run_id)
        if app.get_state(options).values:
            raise ValueError(f"The run {run_id} exists already. Use another id, or continue.")
        return self._go(app, trace, options, {"question": question, "target": str(Path(target or self.config.output / f"{run_id}.md").resolve())})

    def answer(self, run_id, text):
        app, trace, options = self._open(run_id)
        waiting = app.get_state(options).interrupts
        if not waiting:
            raise ValueError(f"The run {run_id} does not wait for an answer.")
        question = waiting[0].value
        if text == "yes" and not question.get("replaces an old file") and Path(question["path"]).exists():
            raise Refused(f"A file appeared at {question['path']} after the question. Move it away, then say yes again.")
        trace.add("person", answer=text)
        return self._go(app, trace, options, Command(resume=text))

    def resume(self, run_id):
        """Go on after a crash. None means: from the last checkpoint."""
        app, trace, options = self._open(run_id)
        saved = app.get_state(options)
        if not saved.next or saved.interrupts:
            raise ValueError(f"The run {run_id} has nothing to continue." + (" It waits for an answer." if saved.interrupts else ""))
        return self._go(app, trace, options, None)
