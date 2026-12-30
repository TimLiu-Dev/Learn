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
    """All jobs of one target, as rows without results. Repeats are spread over the session, not one after the other."""
    jobs = []
    for run in range(1, plan.repeats + 1):
        for tokens in plan.prompt_tokens:
            jobs.append({"kind": "speed", "prompt_tokens": tokens, "write_tokens": plan.write_tokens, "run": run})
        for requests in plan.parallel:
            jobs.append({"kind": "parallel", "requests": requests, "write_tokens": plan.write_tokens, "run": run})
    number = quality.version(cases) if cases else None
    for run in range(1, plan.case_repeats + 1):
        for case in cases:
            jobs.append({"kind": "quality", "case": case["id"], "category": case["category"], "split": case.get("split"),
                         "cases_version": number, "run_code": plan.run_code, "run": run})
    setup = setup_of(target)
    return [{"key": store.key_of(target.name, setup, job), "target": target.name, "setup": setup, **job} for job in jobs]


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
    """Do all open jobs. Returns the number of problems."""
    plan, problems = config.plan, 0
    cases = quality.load_cases(config.folder / plan.cases) if plan.cases else []
    for target in config.targets:
        jobs = [job for job in plan_jobs(plan, target, cases) if only in (None, job["kind"])]
        done = store.finished(store.read(out))
        todo = [job for job in jobs if job["key"] not in done]
        say(f"\n{target.name}: {len(jobs)} jobs, {len(jobs) - len(todo)} already done")
        if not todo:
            continue
        try:
            store.append(out, start_session(target, plan))
        except RequestFailed as error:
            say(f"  skipped: {error}")
            problems += 1
            continue
        in_a_row = 0
        for number, job in enumerate(todo, 1):
            try:
                result = do(job, target, plan, cases)
                in_a_row = 0
            except RequestFailed as error:
                result = {"error": str(error)}
                problems += 1
                in_a_row += 1
            store.append(out, {**job, "time": now(), **result})
            name = job.get("case") or f"{job['kind']} {job.get('prompt_tokens') or job.get('requests')}"
            say(f"  {number}/{len(todo)}  {name:<24} {result.get('error') or short(result)}")
            if in_a_row == GIVE_UP_AFTER:
                say(f"  {GIVE_UP_AFTER} errors in a row. Next target. Start again later: finished jobs are kept.")
                break
    return problems
