"""Load test and drill for the running platform. Requests arrive at a fixed rate, also when the platform is slow, like real users.

    python tools/load.py --key sk-... --rate 1 --seconds 30          exit code 0: the promise was kept
    python tools/load.py --key sk-... --rate 2 --seconds 60          break something in another terminal while it runs

The promise: --share of the requests get their first token in --first seconds, and a complete answer.

    .  all good    s  somebody got 503 or 429 at once    X  somebody waited too long, or got a broken answer
"""
import argparse
import asyncio
import json
import math
import time

import httpx


def percentile(values, share):
    """The smallest value that at least this share of the values does not exceed (nearest rank)."""
    return sorted(values)[max(0, math.ceil(share * len(values)) - 1)] if values else float("nan")


def verdict(status, first, complete, limit):
    """"good", "shed" (a quick no) or "bad". `first` is the time of the first token, or of the refusal."""
    if status in (429, 503):
        return "shed" if first <= limit else "bad"
    return "good" if status == 200 and complete and first is not None and first <= limit else "bad"


async def one(client, a, second, results):
    start, first, tokens, complete, status = time.monotonic(), None, 0, False, 0
    body = {"model": "main", "stream": True, "stream_options": {"include_usage": True}, "max_tokens": a.tokens,
            "messages": [{"role": "user", "content": f"Request {second}. {a.prompt}"}], **({"chat_template_kwargs": {"enable_thinking": False}} if a.no_thinking else {})}
    try:
        async with client.stream("POST", f"{a.url}/v1/chat/completions", json=body) as reply:
            status = reply.status_code
            if status != 200:
                first = time.monotonic() - start
            async for line in reply.aiter_lines():
                complete = complete or line == "data: [DONE]"
                if status == 200 and line.startswith("data: {"):
                    data = json.loads(line[6:])
                    delta = (data.get("choices") or [{}])[0].get("delta", {})
                    if first is None and (delta.get("content") or delta.get("reasoning_content") or delta.get("reasoning")):
                        first = time.monotonic() - start
                    tokens = (data.get("usage") or {}).get("completion_tokens", tokens)
    except httpx.HTTPError:
        pass
    results.append({"second": second, "kind": verdict(status, first, complete, a.first), "first": first, "seconds": time.monotonic() - start, "tokens": tokens})


async def main(a):
    results, tasks = [], []
    async with httpx.AsyncClient(headers={"Authorization": f"Bearer {a.key}"}, timeout=120, limits=httpx.Limits(max_connections=None), trust_env=False) as client:
        start = time.monotonic()
        for n in range(int(a.rate * a.seconds)):
            await asyncio.sleep(max(0, start + n / a.rate - time.monotonic()))
            tasks.append(asyncio.create_task(one(client, a, int(n / a.rate), results)))
        await asyncio.gather(*tasks)
        seconds = time.monotonic() - start
    kinds = {kind: sum(r["kind"] == kind for r in results) for kind in ("good", "shed", "bad")}
    print("".join("X" if "bad" in now else "s" if "shed" in now else "." if now else " "
                  for now in ({r["kind"] for r in results if r["second"] == second} for second in range(a.seconds))))
    answered = [r for r in results if r["tokens"] > 1 and r["first"]]
    share = kinds["good"] / len(results)
    print(f"{len(results)} requests at {a.rate:g} per second: {share:.1%} good, {kinds['shed']} shed, {kinds['bad']} bad")
    print(f"first token: median {percentile([r['first'] for r in answered], 0.5):.2f} s, p95 {percentile([r['first'] for r in answered], 0.95):.2f} s")
    print(f"then: median {percentile([(r['seconds'] - r['first']) / (r['tokens'] - 1) * 1000 for r in answered], 0.5):.0f} ms per token, "
          f"{sum(r['tokens'] for r in results) / seconds:.0f} tokens/s for all requests together")
    print("The promise was kept." if share >= a.share else f"The promise was BROKEN: less than {a.share:.0%} good.")
    return share >= a.share


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--url", default="http://127.0.0.1:9000")
    parser.add_argument("--key", required=True, help="a key with high limits, only for tests")
    parser.add_argument("--rate", type=float, default=1, help="requests per second")
    parser.add_argument("--seconds", type=int, default=30)
    parser.add_argument("--first", type=float, default=2.0, help="promise for the first token, seconds")
    parser.add_argument("--share", type=float, default=0.95)
    parser.add_argument("--tokens", type=int, default=100)
    parser.add_argument("--prompt", default="Explain in simple words why the sea is salty.")
    parser.add_argument("--no-thinking", action="store_true", help="for models that would think first")
    raise SystemExit(0 if asyncio.run(main(parser.parse_args())) else 1)
