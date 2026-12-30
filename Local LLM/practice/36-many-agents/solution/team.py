"""One lead, several workers. The lead plans and writes the answer. The workers only read.

run_team() has the same result as run_agent() of Lesson 27, so both can be compared with the same code.
"""
import json
import time
from concurrent.futures import ThreadPoolExecutor

from agent import Result, run_agent
from office import file_tools

PLAN = """You lead {workers} workers. They cannot see this conversation, and they cannot talk to each other.
Question: {question}
Files: {files}

Divide the reading. Give every worker its own files. If the order of reading matters, use one worker for everything.
Answer with JSON only: {{"tasks": [{{"goal": "what to find and how to report it", "files": ["a.txt"]}}]}}"""

BRIEF = """{goal}
Read only these files, each one completely: {files}
Report one short line for each file, with the facts that the goal needs. Do not leave out a file. Say so if a fact is missing."""

MERGE = """Question: {question}

Your workers reported:
{reports}

Use only these facts. Answer the question."""


def run_team(question, files, chat, limits, workers=4):
    steps, start = [], time.monotonic()

    def call(who, prompt, **options):
        began = time.monotonic()
        reply = chat([{"role": "user", "content": prompt}], max_tokens=limits.reply_tokens, **options)
        steps.append({"kind": "model", "who": who, "turn": 1, "text": reply.text, "calls": [], "finish": reply.finish, "seconds": time.monotonic() - began,
                      "read": reply.usage.get("prompt_tokens", 0), "written": reply.usage.get("completion_tokens", 0)})
        return reply.text

    # 1. Plan. The answer of a model is not a plan until code has checked it.
    text = call("lead: plan", PLAN.format(workers=workers, question=question, files=", ".join(files)))
    try:
        tasks = json.loads(text[text.index("{"):text.rindex("}") + 1])["tasks"]
        tasks = [{"goal": str(t["goal"]), "files": [f for f in t["files"] if f in files]} for t in tasks]
        tasks = [t for t in tasks if t["files"]]
    except (ValueError, KeyError, TypeError):
        tasks = []
    if not tasks:
        return Result("blocked", "The lead made no usable plan.", steps)

    # 2. Work. Each worker starts with an empty context and sees only its own files.
    def work(task):
        return run_agent(BRIEF.format(goal=task["goal"], files=", ".join(task["files"])), file_tools({f: files[f] for f in task["files"]}), chat, limits)

    with ThreadPoolExecutor(workers) as pool:
        results = list(pool.map(work, tasks))
    for number, result in enumerate(results, 1):
        steps += [{**s, "who": f"worker {number}"} for s in result.steps]

    # 3. Join. A worker that failed is reported as failed. It must not disappear.
    missing = sorted(set(files) - {f for t in tasks for f in t["files"]})
    reports = [f"Worker {n} ({r.status}): {r.answer}" for n, r in enumerate(results, 1)]
    if missing:
        reports.append(f"Nobody read: {', '.join(missing)}")
    answer = call("lead: join", MERGE.format(question=question, reports="\n\n".join(reports)))
    return Result("done" if answer.strip() else "blocked", answer, steps)
