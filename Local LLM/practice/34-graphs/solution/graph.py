"""The repair loop of Lesson 33 as a LangGraph graph, with several candidates at the same time.

    START -> check -+-> END                      (all tests pass, or the rounds are used)
              ^     +-> propose, propose, propose  (fan-out: one for each candidate)
              |                 |
              +---- choose <----+                  (fan-in: keep the best one)

    cd practice/34-graphs
    python3.11 -m venv .venv && .venv/bin/pip install -r requirements.txt
    .venv/bin/python solution/graph.py ../33-repair-loop/tasks/release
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
    candidates: Annotated[list[dict], operator.add]  # reducer: parallel nodes add, they do not overwrite
    notes: Annotated[list[str], operator.add]     # what was tried. This list may grow


def build(ask, width=3, max_rounds=3):
    """ask(prompt, stuck) -> (text, tokens), as in Lesson 33."""

    def check(state):
        return {"failures": run_check(state["code"], Path(state["task"], "visible.py"))}

    def route(state):
        if not state["failures"] or state["round"] >= max_rounds:
            return END
        return [Send("propose", state) for _ in range(width)]

    def propose(state):
        text, _ = ask(make_prompt(state["code"], state["failures"], state.get("notes", [])), state["round"])
        code = extract_code(text)
        failures = run_check(code, Path(state["task"], "visible.py")) if code else ["The answer had no code block."] * 999
        return {"candidates": [{"code": code, "failures": failures}]}

    def choose(state):
        best = min(state["candidates"], key=lambda c: len(c["failures"]))
        seen = {f"Another version failed {len(c['failures'])} tests, first: {c['failures'][0]}" for c in state["candidates"] if c["failures"]}
        update = {"round": state["round"] + 1, "notes": sorted(seen), "candidates": Overwrite([])}  # empty the list for the next round
        if len(best["failures"]) < len(state["failures"]):
            update["code"] = best["code"]
        return update

    graph = StateGraph(State)
    graph.add_node("check", check)
    graph.add_node("propose", propose)
    graph.add_node("choose", choose)
    graph.add_edge(START, "check")
    graph.add_conditional_edges("check", route, ["propose", END])
    graph.add_edge("propose", "choose")
    graph.add_edge("choose", "check")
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
