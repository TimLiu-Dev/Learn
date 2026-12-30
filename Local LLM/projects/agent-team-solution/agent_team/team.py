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
    try:
        data = json.loads(text[text.index("{"):text.rindex("}") + 1])
        return data if isinstance(data, dict) else {}
    except ValueError:
        return {}


def with_proof(items, files):
    """Split items with "file" and "quote" into (true, false): is the quote really in the file? Spaces, line breaks and case do not matter."""
    flat = lambda text: re.sub(r"[\s*`]+", " ", str(text)).strip(' "“”.').lower()
    good, bad = [], []
    for item in items if isinstance(items, list) else []:
        if not isinstance(item, dict):
            continue
        quote = flat(item.get("quote", ""))
        ok = len(quote) > 3 and item.get("file") in files.names() and quote in flat(files.read(item["file"]))
        (good if ok else bad).append(item)
    return good, bad


def visible_problems(report, files):
    """What a program can see without a model."""
    problems = []
    if not re.search(r"^\**ANSWER:\**\s*\S", report, re.M):
        problems.append("The last line with ANSWER: is missing.")
    for name in sorted(set(re.findall(r"\[([\w./-]+\.\w+)\]", report)) - set(files.names())):
        problems.append(f"The report names the document {name}, but it does not exist.")
    return problems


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
        text = ""
        try:
            text = agent("lead", prompts.LEAD, f"Question: {state['question']}\n\nAt most {config.workers} parts.\nDocuments:\n" + "\n".join(files.names())).answer
        except BudgetUsed:
            pass  # write() notices it too, and ends the run
        parts = json_in(text).get("parts")
        parts = [{"goal": p["goal"]} for p in parts if isinstance(p, dict) and isinstance(p.get("goal"), str) and p["goal"].strip()] if isinstance(parts, list) else []
        return {"parts": parts[:config.workers] or [{"goal": state["question"]}], "round": 0, "problems": [], "wish": ""}

    def send_parts(state):
        share = int(model.left() * 0.6 / len(state["parts"]))  # the rest is for the writer and the checker
        return [Send("search", {"number": n, "goal": p["goal"], "share": share}) for n, p in enumerate(state["parts"], 1)]

    def search(job):
        result = {"number": job["number"], "goal": job["goal"], "status": "budget", "facts": [], "missing": "", "dropped": 0}
        try:
            for note in ("", " The last try was useless, because the answer was not JSON."):  # a second try only for this mistake
                answer = agent(f"worker {job['number']}", prompts.WORKER, f"Goal: {job['goal']}\n\n{prompts.ONLY_JSON}{note}", files.tools(), tokens=max(1, job["share"]))
                data = json_in(answer.answer) if answer.status == "done" else {}
                if answer.status != "done" or "facts" in data:
                    break
            good, bad = with_proof(data.get("facts"), files)
            status = "unreadable" if answer.status == "done" and "facts" not in data else answer.status
            result.update(status=status, facts=good, missing=str(data.get("missing", "")), dropped=len(bad))
        except BudgetUsed:
            pass
        return {"found": [result]}

    def write(state):
        lines = []
        for w in sorted(state["found"], key=lambda w: w["number"]):
            lines += [f"[{f['file']}] {f.get('fact', '')} (quote: {f['quote']!r})" for f in w["facts"]]
            if w["status"] != "done" or w["missing"] or w["dropped"]:
                lines.append(f"Worker {w['number']} ({w['status']}) had the goal: {w['goal']} Not found: {w['missing'] or 'nothing reported'}. {w['dropped']} facts were removed, because the quote was wrong.")
        task = f"Question: {state['question']}\n\nFacts:\n" + "\n".join(lines or ["none"])
        if state["problems"] or state["wish"]:
            task += f"\n\nYour last report:\n{state['report']}\n\nRepair it:\n" + "\n".join(state["problems"] + [state["wish"]])
        try:
            answer = agent("writer", prompts.WRITER, task)
            if answer.status == "budget":
                raise BudgetUsed(answer.answer)
        except BudgetUsed as reason:
            text = state.get("report") or "# Not finished\n\n" + "\n".join(lines) + "\n\nANSWER: unknown"
            return {"report": f"{text}\n", "status": "budget", "problems": [str(reason)], "wish": "", "round": config.rounds}
        return {"report": answer.answer, "wish": "", "round": state["round"] + 1, "status": "done"}

    def check(state):
        if state["status"] == "budget":
            return {}
        problems, doubts, checked = visible_problems(state["report"], files), [], False
        try:
            answer = agent("checker", prompts.CHECKER, f"Question: {state['question']}\n\nReport:\n{state['report']}\n\n{prompts.ONLY_JSON}", files.tools())
            data = json_in(answer.answer) if answer.status == "done" else {}
            checked = "problems" in data
            proven, rest = with_proof(data.get("problems"), files)
            doubts = [str(p.get("problem", "")) for p in rest]
            problems += [f"{p.get('problem', '')} [{p['file']}]: {p['quote']!r}" for p in proven]
        except BudgetUsed:
            pass
        return {"problems": problems, "doubts": doubts, "status": "open_problems" if problems else "done" if checked and not doubts else "unchecked"}

    def after_check(state):
        return "write" if state["problems"] and state["round"] < config.rounds and model.left() else "approve"

    def approve(state):
        text = with_notes(state)
        if files.is_free(state["target"]):
            return Command(goto="save", update={"report": text})
        # The node starts again from its first line after the answer. Nothing above has an effect outside.
        target = Path(state["target"])  # start() has resolved it. A second time could lead to another place
        answer = interrupt({"path": str(target), "replaces an old file": target.exists(), "text": text, "choices": "yes, no, or a wish"})
        if answer == "yes":
            return Command(goto="save", update={"report": text, "approved": digest(target, text)})
        if answer == "no":
            return Command(goto=END, update={"status": "refused"})
        return Command(goto="write", update={"wish": str(answer), "problems": [], "round": 0})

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
