"""The repair loop of Lesson 33 as a LangGraph graph, with several candidates at the same time.

    START -> check -+-> END                      (all tests pass, or the rounds are used)
              ^     +-> propose, propose, propose  (fan-out: one for each candidate)
              |                 |
              +---- choose <----+                  (fan-in: keep the best one)

    cd practice/34-graphs
    python3.11 -m venv .venv && .venv/bin/pip install -r requirements.txt
    .venv/bin/python graph.py ../33-repair-loop/tasks/release
"""
import operator
import sys
from pathlib import Path
from typing import Annotated, TypedDict

from langgraph.graph import END, START, StateGraph
from langgraph.types import Overwrite, Send

PRACTICE = next(p for p in Path(__file__).resolve().parents if (p / "llm.py").exists())
sys.path[:0] = [str(PRACTICE), str(PRACTICE / "33-repair-loop")]
from loop import extract_code, make_prompt, run_check  # the finished helpers of Lesson 33


class State(TypedDict, total=False):
    task: str                                     # folder with visible.py
    code: str                                     # best version until now
    failures: list[str]                           # of the best version
    round: int
    candidates: list[dict]                        # TODO: parallel nodes write here. What must happen to their lists?
    notes: Annotated[list[str], operator.add]     # what was tried. This list may grow


def build(ask, width=3, max_rounds=3):
    """ask(prompt, stuck) -> (text, tokens), as in Lesson 33."""

    def check(state):
        return {"failures": run_check(state["code"], Path(state["task"], "visible.py"))}

    def route(state):
        # TODO: END if nothing fails or the rounds are used. Otherwise a list with `width` Send objects for "propose".
        return END

    def propose(state):
        text, _ = ask(make_prompt(state["code"], state["failures"], state.get("notes", [])), state["round"])
        code = extract_code(text)
        failures = run_check(code, Path(state["task"], "visible.py")) if code else ["The answer had no code block."] * 999
        return {"candidates": [{"code": code, "failures": failures}]}

    def choose(state):
        # TODO: count the round. Take the code of the best candidate only if fewer tests fail than before.
        # Write one note for each different first failure, so that the next round knows what did not work.
        # Empty the list of candidates for the next round (Overwrite).
        return {"round": state["round"] + 1}

    graph = StateGraph(State)
    graph.add_node("check", check)
    graph.add_node("propose", propose)
    graph.add_node("choose", choose)
    graph.add_edge(START, "check")
    # TODO: the conditional edge after check, and the two edges that close the cycle
    return graph.compile()


if __name__ == "__main__":
    from loop import ask_local

    app = build(ask_local)
    print(app.get_graph().draw_mermaid())
    task = Path(sys.argv[1])
    start = {"task": str(task), "code": (task / "code.py").read_text(), "round": 0}
    config = {"max_concurrency": 3, "recursion_limit": 20}  # at most 3 requests at once, at most 20 steps
    final = None
    for update in app.stream(start, config, stream_mode="updates"):
        for node, change in update.items():
            if node == "check":
                print(f"check    {len(change['failures'])} tests fail")
            elif node == "propose":
                print(f"propose  a version with {len(change['candidates'][0]['failures'])} failures")
            else:
                print(f"choose   round {change['round']}: {'a better version' if 'code' in change else 'nothing better'}")
            final = {**(final or start), **change}
    print("=> all tests pass" if not final["failures"] else f"=> gave up, {len(final['failures'])} tests fail")
