"""The team against a single agent: same questions, same model, same tools, same number of tokens."""
import hashlib
import json
import re
import time
from collections import defaultdict
from math import comb
from statistics import median

from . import prompts
from .budget import BudgetUsed, Model, Trace
from .files import Files
from .loop import Limits, run_agent
from .team import Team

MAX_ATTEMPTS = 5  # of the single agent, for one run of the team


def load_tasks(path, only=None):
    tasks = [json.loads(line) for line in open(path) if line.strip()]
    wanted = only.split(",") if only else None
    return [t for t in tasks if not wanted or t["id"] in wanted]


# Judge one answer

def answer_of(text):
    """The last ANSWER: line as a normal form: lower case, parts sorted, no Markdown. None if there is no such line."""
    found = re.findall(r"^\W*ANSWER:(.*)$", text or "", re.M)
    if not found:
        return None
    parts = {re.sub(r"[*`\"']", "", part).strip(" .").lower() for part in found[-1].split(",")}
    return ", ".join(sorted(parts - {""})) or None


def is_right(answer, task):
    """`answer` comes from answer_of(). The task may allow several forms: "answer" is a text or a list of texts."""
    allowed = task["answer"] if isinstance(task["answer"], list) else [task["answer"]]
    return answer is not None and answer in [answer_of(f"ANSWER: {a}") for a in allowed]


# Compare in a fair way

def majority(answers):
    """The most frequent answer. With a tie, the first one. None does not vote."""
    answers = [a for a in answers if a is not None]
    return max(answers, key=answers.count) if answers else None


def same_tokens(attempts, budget):
    """(answer, tokens) of a single agent that may use `budget`: the majority of all attempts that fit, in their order. The first always counts."""
    used, answers = 0, []
    for a in attempts:
        if answers and used + a["tokens"] > budget:
            break
        used += a["tokens"]
        answers.append(a["answer"])
    return majority(answers), used


def sign_test(better, worse):
    """The chance of a difference at least this large if both were equal. Ties are left out (Lesson 20)."""
    n = better + worse
    return min(1.0, 2 * sum(comb(n, k) for k in range(max(better, worse), n + 1)) / 2**n) if n else 1.0


def summary(rows, tasks):
    """System -> {"right": {task: [True, False, ...]}, "tokens": [...], "seconds": [...]}, only for complete pairs of team and single agent."""
    known = {t["id"]: t for t in tasks}
    teams, solos = {}, defaultdict(list)
    for r in rows:
        if r["task"] in known:
            if r["system"] == "team":
                teams[r["task"], r["run"]] = r
            else:
                solos[r["task"], r["run"]].append(r)
    systems = {name: {"right": defaultdict(list), "tokens": [], "seconds": []} for name in ("team", "single agent, once", "single agent, same tokens")}
    for key, team in sorted(teams.items()):
        attempts = sorted(solos.get(key, []), key=lambda r: r["attempt"])
        if not attempts:
            continue
        voted, used = same_tokens(attempts, team["tokens"])
        counted = [a["seconds"] for n, a in enumerate(attempts) if sum(b["tokens"] for b in attempts[:n + 1]) <= used]
        for name, answer, tokens, seconds in [("team", team["answer"], team["tokens"], team["seconds"]),
                                              ("single agent, once", attempts[0]["answer"], attempts[0]["tokens"], attempts[0]["seconds"]),
                                              ("single agent, same tokens", voted, used, sum(counted))]:
            systems[name]["right"][key[0]].append(is_right(answer, known[key[0]]))
            systems[name]["tokens"].append(tokens)
            systems[name]["seconds"].append(seconds)
    return systems


# Run and report

def version(config, task):
    """Another question, document, prompt, model or limit is another experiment, so old rows do not count for it."""
    files = Files(config.docs, config.output)
    texts = [task["question"], *(f"{n}\n{files.read(n)}" for n in files.names()), prompts.LEAD, prompts.WORKER, prompts.WRITER, prompts.CHECKER, prompts.SINGLE,
             json.dumps([config.workers, config.rounds, config.tokens, config.seconds, config.turns, config.reply_tokens, config.request, sorted({s["model"] for s in config.servers})], sort_keys=True)]
    return hashlib.sha256("\0".join(texts).encode()).hexdigest()[:12]


def run_single(config, chat, question, trace):
    model = Model(chat, trace, config.tokens, config.seconds, config.request)
    limits = Limits(turns=30, tokens=int(config.tokens * 0.8), seconds=config.seconds, reply_tokens=config.reply_tokens, result_chars=20_000)
    ask = lambda text, tools: run_agent([{"role": "system", "content": prompts.SINGLE}, {"role": "user", "content": text}], tools, model.as_agent("single"), limits)
    try:
        result = ask(question, Files(config.docs, config.output).tools())
        if result.status == "budget":  # the team keeps tokens for its writer, so the single agent also gets a last call
            found = dict.fromkeys(s["result"] for s in result.steps if s["kind"] == "tool")
            result = ask(f"{question}\n\nYou may not search any more. This is what you found:\n\n" + "\n\n".join(found), {})
        return result.status, result.answer
    except BudgetUsed:
        return "budget", ""


def evaluate(config, tasks, runs):
    results = Trace(config.runs / "eval.jsonl")
    team, stamp = Team(config), time.strftime("%m%d%H%M%S")
    for run in range(1, runs + 1):
        for task in tasks:
            v = version(config, task)
            old = [r for r in results.rows() if r["kind"] == "result" and (r["task"], r["run"], r["version"]) == (task["id"], run, v)]

            def add(system, attempt, status, text, trace, began):
                row = {"task": task["id"], "run": run, "version": v, "system": system, "attempt": attempt, "status": status, "answer": answer_of(text),
                       "tokens": trace.tokens(), "seconds": round(time.monotonic() - began, 1), "trace": trace.path.name}
                if system == "team":  # did the checker help? Compare the first draft with the end
                    drafts = [r["text"] for r in trace.rows() if r["kind"] == "model" and r["who"] == "writer"]
                    row["first draft"] = answer_of(drafts[0]) if drafts else None
                results.add("result", **row)
                old.append(row)
                print(f"run {run}  {task['id']:<12} {system:<6} {'right' if is_right(row['answer'], task) else 'WRONG'}  {row['tokens']:>7,} tokens  {row['seconds']:>5} s  {row['answer']}", flush=True)

            began = time.monotonic()
            if not any(r["system"] == "team" for r in old):
                name = f"eval-{task['id']}-{run}-{stamp}"
                result = team.start(name, task["question"])
                add("team", 1, result["status"], result["report"], Trace(config.runs / f"{name}.jsonl"), began)
            budget = next(r["tokens"] for r in old if r["system"] == "team")
            while True:
                solo = [r for r in old if r["system"] == "single"]
                if solo and (sum(r["tokens"] for r in solo) >= budget or len(solo) >= MAX_ATTEMPTS):
                    break
                began, trace = time.monotonic(), Trace(config.runs / f"eval-{task['id']}-{run}-single{len(solo) + 1}-{stamp}.jsonl")
                status, text = run_single(config, team.chat, task["question"], trace)
                add("single", len(solo) + 1, status, text, trace, began)


def report(config, tasks):
    versions = {t["id"]: version(config, t) for t in tasks}
    rows = [r for r in Trace(config.runs / "eval.jsonl").rows() if r["kind"] == "result" and versions.get(r["task"]) == r["version"]]
    systems = summary(rows, tasks)
    if not systems["team"]["tokens"]:
        return "No results for these questions, documents, prompts and settings yet."
    lines = ["| System | Right | Stable tasks | Tokens, median | Seconds, median | Tokens for each right answer |", "|---|---|---|---|---|---|"]
    for name, s in systems.items():
        right, total = sum(map(sum, s["right"].values())), sum(map(len, s["right"].values()))
        lines.append(f"| {name} | {right} of {total} | {sum(map(all, s['right'].values()))} of {len(s['right'])} | {median(s['tokens']):,.0f} | {median(s['seconds']):.0f} | {sum(s['tokens']) / right if right else float('inf'):,.0f} |")
    names = list(systems)
    lines += ["", "| Task | " + " | ".join(names) + " |", "|---|" + "---|" * len(names)]
    lines += [f"| {t} | " + " | ".join(f"{sum(systems[n]['right'][t])}/{len(systems[n]['right'][t])}" for n in names) + " |" for t in systems["team"]["right"]]
    lines.append("")
    for other in names[1:]:
        gaps = [sum(systems["team"]["right"][t]) - sum(systems[other]["right"][t]) for t in systems["team"]["right"]]
        better, worse = sum(g > 0 for g in gaps), sum(g < 0 for g in gaps)
        p = sign_test(better, worse)
        lines.append(f"Team against {other}: better in {better} tasks, worse in {worse}, equal in {len(gaps) - better - worse}. p = {p:.2f}, {'clear' if p < 0.05 else 'not clear'}.")
    drafts = [(is_right(r["first draft"], t), is_right(r["answer"], t)) for r in rows if r["system"] == "team" for t in tasks if t["id"] == r["task"]]
    lines.append(f"The checker repaired {drafts.count((False, True))} wrong drafts and damaged {drafts.count((True, False))} right ones, in {len(drafts)} runs.")
    return "\n".join(lines)
