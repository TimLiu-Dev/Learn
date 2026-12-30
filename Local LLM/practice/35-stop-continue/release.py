"""Release notes: a local model writes them, a person approves them, then they are published. It can be killed at any moment.

    START -> collect -> draft -> approve -+-> publish -> END
                          ^               +-> END        (no)
                          +---------------+              (change it)

    cd practice/35-stop-continue
    python3.11 -m venv .venv && .venv/bin/pip install -r requirements.txt
    .venv/bin/python release.py start  v1.5.0
    .venv/bin/python release.py answer v1.5.0 yes        or: no, or: "shorter please"
    .venv/bin/python release.py continue v1.5.0          after a crash

The version is the thread id: one version, one story. Options: --fake (no model), --slow (time to kill it).
"""
import json
import operator
import os
import sqlite3
import sys
import time
from pathlib import Path
from typing import Annotated, TypedDict

from langgraph.checkpoint.sqlite import SqliteSaver
from langgraph.graph import END, START, StateGraph
from langgraph.types import Command, interrupt

HERE = Path(__file__).resolve().parent
PRACTICE = next(p for p in HERE.parents if (p / "llm.py").exists())
FOLDER = PRACTICE / "35-stop-continue"
RUN = Path(os.environ.get("RUN_FOLDER", FOLDER / "run"))


class State(TypedDict, total=False):
    version: str
    changes: list[str]
    draft: str
    wish: str                                  # what the person wants to change
    log: Annotated[list[str], operator.add]    # which node ran, in which process


def note(name):
    line = f"{name} (process {os.getpid()})"
    print(line, flush=True)
    return [line]


def publish_once(version, text):
    """The side effect. TODO: a second call for the same version must change nothing and return False."""
    with sqlite3.connect(RUN / "published.sqlite") as db:
        db.execute("CREATE TABLE IF NOT EXISTS releases (version TEXT, text TEXT)")
        return db.execute("INSERT INTO releases VALUES (?, ?)", (version, text)).rowcount == 1


def build(ask, checkpointer, wait=0.0):
    def collect(state):
        lines = (FOLDER / "changes.txt").read_text().splitlines()
        return {"changes": [l for l in lines if l.startswith(("feat", "fix"))], "log": note("collect")}

    def draft(state):
        wish = f"\nChange this draft: {state['draft']}\nWish: {state['wish']}" if state.get("wish") else ""
        text = ask("Write release notes for users of an app: one short sentence for each change, no heading.\n"
                   + "\n".join(state["changes"]) + wish)
        log = note("draft")
        time.sleep(wait)  # --slow: the model has answered, but the node is not finished
        return {"draft": text, "wish": "", "log": log}

    def approve(state):
        # TODO: ask a person with interrupt(). The payload is a dict with version, text and choices.
        # yes: go to publish. no: go to END. Every other answer is a wish: save it in `wish` and go to draft.
        return Command(goto="publish", update={"log": note("approve: nobody was asked")})

    def publish(state):
        new = publish_once(state["version"], state["draft"])
        log = note("publish" if new else "publish: was already done")
        time.sleep(wait)  # --slow: published, but the graph does not know it yet
        return {"log": log}

    graph = StateGraph(State)
    graph.add_node("collect", collect)
    graph.add_node("draft", draft)
    graph.add_node("approve", approve, destinations=("publish", "draft", END))
    graph.add_node("publish", publish)
    graph.add_edge(START, "collect")
    graph.add_edge("collect", "draft")
    graph.add_edge("draft", "approve")
    graph.add_edge("publish", END)
    return graph.compile(checkpointer=checkpointer)


def ask_local(prompt):
    sys.path.insert(0, str(PRACTICE))
    from llm import chat
    return chat(prompt, max_tokens=400, chat_template_kwargs={"enable_thinking": False}).text.strip()


def main(arguments):
    fake, slow = "--fake" in arguments, "--slow" in arguments
    action, version, *rest = [a for a in arguments if not a.startswith("--")]
    RUN.mkdir(exist_ok=True)
    db = sqlite3.connect(RUN / "checkpoints.sqlite", check_same_thread=False)
    app = build((lambda prompt: f"Notes ({prompt.count(chr(10))} lines read)") if fake else ask_local, SqliteSaver(db), 5 if slow else 0)
    config = {"configurable": {"thread_id": version}, "recursion_limit": 30}
    saved = app.get_state(config)

    if action == "start":
        if saved.values:
            sys.exit(f"{version} exists already. Next: {saved.next or 'finished'}. Use continue or answer.")
        step = {"version": version}
    elif action == "answer":
        if not saved.interrupts:
            sys.exit(f"{version} does not wait for an answer.")
        step = Command(resume=rest[0])
    else:
        if not saved.next:
            sys.exit(f"{version}: nothing to continue.")
        step = None  # None means: go on from the last checkpoint
    result = app.invoke(step, config, version="v2")  # TODO: which durability?
    if result.interrupts:
        print("WAITING FOR A PERSON", json.dumps(result.interrupts[0].value, indent=2, ensure_ascii=False), sep="\n")
    else:
        print("FINISHED", *result.value["log"], sep="\n  ")


if __name__ == "__main__":
    main(sys.argv[1:])
