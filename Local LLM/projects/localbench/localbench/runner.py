"""Plan all jobs, leave out the finished ones, do the rest, and save after every job."""
import datetime
import platform
import time

from . import __version__, quality, speed, store
from .client import RequestFailed, ask, models, server_facts

PARALLEL_PROMPT = 100   # tokens
GIVE_UP_AFTER = 3       # errors in a row on one target


def setup_of(target):
    """Another model, option or setting is another experiment. Another address or key is not."""
    return store.key_of(target.model, target.options, target.machine, target.runtime, target.settings)


def plan_jobs(plan, target, cases):
    """All jobs of one target, as rows without results.

    kind "speed":     prompt_tokens, write_tokens, run          (every length in plan.prompt_tokens)
    kind "parallel":  requests, write_tokens, run               (every number in plan.parallel)
    kind "quality":   case (the id), category, split, cases_version, run_code, run
                      cases can be empty: then call quality.version(cases) not at all

    `run` counts from 1 to plan.repeats, for quality to plan.case_repeats. Spread the repeats: first run 1 of
    everything, then run 2. If the Mac gets warm, this changes all measurements a little and not one of them a lot.

    Every row also gets: target (the name), setup = setup_of(target), and
    key = store.key_of(target name, setup, all other fields of the job).
    """
    raise NotImplementedError("plan_jobs")


def do(job, target, plan, cases):
    if job["kind"] == "speed":
        return speed.single(target, job["prompt_tokens"], job["write_tokens"], plan.timeout)
    if job["kind"] == "parallel":
        return speed.together(target, job["requests"], PARALLEL_PROMPT, job["write_tokens"], plan.timeout)
    case = next(case for case in cases if case["id"] == job["case"])
    return quality.run_case(target, case, plan.run_code, plan.timeout)


def now():
    return datetime.datetime.now().astimezone().isoformat(timespec="seconds")


def start_session(target, plan):
    """Load the model with one short request, then write down everything that can change the result."""
    if target.model not in models(target):
        raise RequestFailed(f"{target.model} is not on this server. It has: {', '.join(models(target))}")
    start = time.perf_counter()
    ask(target, speed.make_prompt(20), 64, plan.timeout)
    warm_up = round(time.perf_counter() - start, 1)
    return {"kind": "session", "target": target.name, "setup": setup_of(target), "time": now(), "model": target.model,
            "machine": target.machine, "runtime": target.runtime, "settings": target.settings, "options": target.options,
            "warm_up_seconds": warm_up, **server_facts(target), "localbench": __version__,
            "client": f"Python {platform.python_version()}, {platform.platform()}"}


def short(result):
    if "passed" in result:
        return {True: "pass", False: "FAIL", None: "skip"}[result["passed"]] + ("  " + "; ".join(result["reasons"])[:90] if result["reasons"] else "")
    if "ttft" in result:
        return f"first token {result['ttft']:.2f} s, writing {result['write_speed']:.1f} tokens/s"
    return f"all requests together {result['total_speed']:.1f} tokens/s"


def run(config, out, only=None, say=print):
    """Do all open jobs of all targets. Return the number of problems.

    1. Load the cases if the plan has a file: config.folder / plan.cases
    2. For every target: plan the jobs, keep only the kind `only` if it is given, leave out store.finished(...).
       No open jobs: go on, without a request.
    3. Save the row of start_session(). If it raises RequestFailed: one problem, go on with the next target.
    4. Do every open job, and save it at once: the job, "time": now(), and the result, or "error" if RequestFailed came.
       An error is one problem. After GIVE_UP_AFTER errors in a row, go on with the next target.

    Tell the user what happens with say(...). short(result) gives a text for one result.
    """
    raise NotImplementedError("run")
