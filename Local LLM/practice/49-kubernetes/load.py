"""Sends requests to the gateway from many users at once, and prints one line every 5 seconds.

    python practice/49-kubernetes/load.py --users 80 --seconds 240 --key sk-...
"""
import argparse
import asyncio
import time

import httpx

parser = argparse.ArgumentParser()
parser.add_argument("--url", default="http://localhost:9000/v1")
parser.add_argument("--key", required=True)
parser.add_argument("--users", type=int, default=40)
parser.add_argument("--seconds", type=int, default=120)
parser.add_argument("--tokens", type=int, default=128)
args = parser.parse_args()
first, failed = [], []


async def user(client, end):
    while time.monotonic() < end:
        start = time.monotonic()
        body = {"model": "main", "stream": True, "max_tokens": args.tokens, "messages": [{"role": "user", "content": "Tell me about the sea."}]}
        try:
            async with client.stream("POST", f"{args.url}/chat/completions", json=body) as reply:
                reply.raise_for_status()
                seen = done = False
                async for line in reply.aiter_lines():
                    if line.startswith("data: ") and not seen:
                        seen = True
                        first.append(time.monotonic() - start)
                    done = done or line == "data: [DONE]"
                if not done:  # the status is 200, but the model server died in the middle
                    failed.append("broken answer")
        except httpx.HTTPError as error:
            failed.append(str(error)[:80])
            await asyncio.sleep(1)


async def main():
    limits = httpx.Limits(max_connections=None)
    async with httpx.AsyncClient(headers={"Authorization": f"Bearer {args.key}"}, timeout=120, limits=limits) as client:
        end = time.monotonic() + args.seconds
        users = [asyncio.create_task(user(client, end)) for _ in range(args.users)]
        while time.monotonic() < end:
            await asyncio.sleep(5)
            times, errors = sorted(first), list(failed)
            first.clear(), failed.clear()
            middle = f"median first token {times[len(times) // 2]:5.1f} s" if times else "no answer"
            print(f"{args.seconds - (end - time.monotonic()):5.0f} s  {len(times):4} answers  {middle}  {len(errors)} errors {errors[-1] if errors else ''}", flush=True)
        await asyncio.gather(*users)

asyncio.run(main())
