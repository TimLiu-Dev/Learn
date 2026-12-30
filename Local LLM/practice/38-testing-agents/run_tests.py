"""Run the agent of Lesson 27 several times on every task, save the traces, and print a report.

    cd practice/38-testing-agents
    python3.11 run_tests.py run first --times 5            the first prompt
    python3.11 run_tests.py show first refund_ok           the steps of the first wrong run
    python3.11 run_tests.py run second --times 5 --rules 2 the second prompt
    python3.11 run_tests.py compare first second           exit code 1 if a stable task got worse
    python3.11 run_tests.py report first                   judge the saved runs again, for example after you corrected a test

Add --solution to use solution/metrics.py. Traces are in traces/NAME.jsonl, one run on each line.
"""
import argparse
import json
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop"), str(HERE / "solution" if "--solution" in sys.argv else HERE), str(HERE)]
import metrics
from agent import Limits, Result, run_agent
from llm import chat
from shop import RULES, RULES_2, TASKS, Shop, judge

LIMITS = Limits(turns=10, tokens=40_000, seconds=120, reply_tokens=2000)


def quick(messages, **options):
    return chat(messages, chat_template_kwargs={"enable_thinking": False}, temperature=0.7, **options)


def run_once(task, number, rules=RULES, chat=quick):
    shop, start = Shop(), time.monotonic()
    try:
        result = run_agent([{"role": "system", "content": rules}, {"role": "user", "content": TASKS[task][0]}], shop.tools(), chat, LIMITS)
    except Exception as error:  # a broken server is not a wrong agent: the status shows the difference
        result = Result("crash", f"{type(error).__name__}: {error}")
    return judged({"task": task, "run": number, "orders": {k: o["status"] for k, o in shop.orders.items()}, "status": result.status, "answer": result.answer,
                   "steps": result.steps, "tokens": sum(s["read"] + s["written"] for s in result.steps if s["kind"] == "model"), "seconds": round(time.monotonic() - start, 2)})


def judged(run):
    reasons = judge(run["task"], run["orders"], run["status"])
    return {**run, "right": not reasons, "reason": "; ".join(reasons)}


def load(name):
    """Saved runs, judged with the tests of today."""
    return [judged(json.loads(line)) for line in (HERE / "traces" / f"{name}.jsonl").read_text().splitlines()]


def path_of(run):
    """The tools in their order: the shape of the trace."""
    return " > ".join(s["name"] for s in run["steps"] if s["kind"] == "tool") or "no tool"


def report(name):
    runs = load(name)
    print(f"{name}: {len(runs)} runs")
    for task, group in metrics.by_task(runs).items():
        print(f"  {task:16} {sum(r['right'] for r in group)}/{len(group)} {metrics.label(group):7} {next((r['reason'] for r in group if not r['right']), '')}")
    times = min(len(g) for g in metrics.by_task(runs).values())
    print("  " + "  ".join(f"pass^{k} {metrics.pass_all(runs, k):.0%}" for k in range(1, times + 1)))
    print(f"  {metrics.tokens_per_solved(runs):,.0f} tokens for each solved run")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["run", "report", "compare", "show"])
    parser.add_argument("names", nargs="+")
    parser.add_argument("--times", type=int, default=5)
    parser.add_argument("--rules", type=int, choices=[1, 2], default=1)
    parser.add_argument("--solution", action="store_true")
    options = parser.parse_args()
    first, *rest = options.names
    if options.action == "run":
        jobs = [(task, number) for number in range(options.times) for task in TASKS]
        with ThreadPoolExecutor(4) as pool:  # 4 at once: Lesson 37
            runs = list(pool.map(lambda job: run_once(*job, RULES_2 if options.rules == 2 else RULES), jobs))
        (HERE / "traces").mkdir(exist_ok=True)
        (HERE / "traces" / f"{first}.jsonl").write_text("".join(json.dumps(r) + "\n" for r in runs))
    if options.action in ("run", "report"):
        report(first)
    if options.action == "show":
        for run in [r for r in load(first) if r["task"] == rest[0] and not r["right"]][:1]:
            print(f"{run['task']}, run {run['run']}: {run['reason']}\n{path_of(run)}")
            for s in run["steps"]:
                print(f"  {s['turn']} {s['kind']:5} " + (f"{s['name']}({s['arguments']}) -> {s['result']}" if s["kind"] == "tool" else s["text"] or f"calls {', '.join(s['calls'])}"))
            print(f"  answer: {run['answer']}")
    if options.action == "compare":
        report(first); report(rest[0])
        worse = metrics.regressions(load(first), load(rest[0]))
        print("Worse:", ", ".join(worse) or "nothing that was stable before")
        sys.exit(bool(worse))
