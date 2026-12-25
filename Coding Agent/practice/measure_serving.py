"""Lesson 0023. How fast is your server, alone and with several users?  python practice/measure_serving.py"""

import asyncio
import statistics
import time

import anthropic

from model import MODEL, client

server = anthropic.AsyncAnthropic(base_url=client.base_url, api_key=client.api_key, timeout=300)
PROMPT = "Explain in about 150 words what an Android ViewModel is for."


async def one_request() -> tuple[float, float, int]:
    start, first = time.monotonic(), None
    async with server.messages.stream(model=MODEL, max_tokens=600, messages=[{"role": "user", "content": PROMPT}]) as stream:
        async for part in stream:
            if part.type == "content_block_delta":
                first = first or time.monotonic() - start  # the first piece of any kind, thinking included
        final = await stream.get_final_message()
    return first or 0.0, time.monotonic() - start, final.usage.output_tokens


async def main() -> None:
    await one_request()  # the first request loads the model, so it is not measured
    for users in (1, 2, 4):
        start = time.monotonic()
        results = await asyncio.gather(*(one_request() for _ in range(users)))
        wall = time.monotonic() - start
        print(f"{users} user(s): first token after {statistics.median(r[0] for r in results):.2f} s, "
              f"{sum(r[2] for r in results) / wall:.0f} tokens per second for all, "
              f"{statistics.median(r[2] / r[1] for r in results):.0f} per user")


asyncio.run(main())
