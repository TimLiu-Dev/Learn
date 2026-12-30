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

    # TODO 1. Plan: call("lead: plan", PLAN...). Find the JSON in the text and check it: only files that exist, no empty task.
    #         No usable plan: return Result("blocked", ...).
    # TODO 2. Work: run_agent(BRIEF..., file_tools(only its files), chat, limits) for each task, `workers` at the same time.
    #         Add the steps of each worker to `steps`, with "who": "worker 1" and so on.
    # TODO 3. Join: call("lead: join", MERGE...). The reports must also say which worker failed and which files nobody read.
    return Result("blocked", "run_team is not written yet", steps)
