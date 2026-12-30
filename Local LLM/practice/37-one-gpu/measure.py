"""How many agents can one GPU serve? Three measurements. Start with the server idle.

    python3.11 measure.py parallel MODEL             1, 2, 4 and 8 requests at the same time
    python3.11 measure.py prefix MODEL               4 agents with the same long beginning, or with different ones
    python3.11 measure.py swap MODEL_A MODEL_B       one model, then two models in turn
"""
import statistics
import sys
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from llm import chat

FAST = {"chat_template_kwargs": {"enable_thinking": False}}
RULES = "".join(f"Rule {n}: a report names the service, the time in minutes, the cause and the next step number {n * 7}. " for n in range(230))


def at_once(jobs):
    """Run the functions at the same time. Return (seconds until all are ready, results)."""
    start = time.perf_counter()
    with ThreadPoolExecutor(len(jobs)) as pool:
        results = [f.result() for f in [pool.submit(job) for job in jobs]]
    return time.perf_counter() - start, results


def parallel(model):
    print("at once   all together, tokens/s   each one, tokens/s   seconds until all are ready")
    job = lambda: chat(f"{uuid.uuid4()} Write a long story about a lighthouse keeper.", model, max_tokens=250, temperature=0.8, **FAST)
    job()  # loads the model
    for count in (1, 2, 4, 8):
        seconds, replies = at_once([job] * count)
        tokens = sum(r.usage["completion_tokens"] for r in replies)
        print(f"{count:>7}   {tokens / seconds:>23.0f}   {tokens / seconds / count:>18.0f}   {seconds:>10.1f}")


def prefix(model):
    chat("hi", model, max_tokens=2, **FAST)
    def agent(beginning, number):
        return lambda: chat([{"role": "system", "content": beginning}, {"role": "user", "content": f"Agent {number}: answer with the number of the last rule."}], model, max_tokens=8, **FAST)
    for name in ("different beginnings", "same beginning", "same beginning, one agent goes first") * 2:
        shared = f"{uuid.uuid4()} {RULES}"
        jobs = [agent(shared if name.startswith("same") else f"{uuid.uuid4()} {RULES}", n) for n in range(4)]
        first = 0
        if name.endswith("first"):
            first, _ = at_once(jobs[:1])
            jobs = jobs[1:]
        seconds, replies = at_once(jobs)
        read = sum(r.usage["prompt_tokens"] for r in replies)
        cached = sum((r.usage.get("prompt_tokens_details") or {}).get("cached_tokens", 0) for r in replies)
        print(f"{name:38} {first + seconds:5.1f} s   {cached:,} of {read:,} tokens came from the cache")


def swap(a, b):
    ask = lambda model: at_once([lambda: chat(f"{uuid.uuid4()} Say hello.", model, max_tokens=8, **FAST)])[0]
    ask(b); ask(a)
    print(f"{a} three times: {statistics.median(ask(a) for _ in range(3)):.2f} s for each request")
    print("in turn:", ", ".join(f"{ask(m):.2f} s" for m in (b, a, b, a)))


if __name__ == "__main__":
    {"parallel": parallel, "prefix": prefix, "swap": swap}[sys.argv[1]](*sys.argv[2:])
