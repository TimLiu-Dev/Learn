"""Speed measurements: one request, and several requests at once."""
import statistics
import time
import uuid
from concurrent.futures import ThreadPoolExecutor

from .client import ask

FILLER = "The quick brown fox jumps over the lazy dog near the quiet river bank. "  # about 15 tokens


def make_prompt(tokens):
    """About `tokens` tokens. The first line is always new, so the server cannot reuse its prompt cache."""
    return f"Run {uuid.uuid4()}.\n" + FILLER * (tokens // 15) + "\nWrite a long story about a lighthouse keeper."


def single(target, prompt_tokens, write_tokens, timeout=600):
    answer = ask(target, make_prompt(prompt_tokens), write_tokens, timeout)
    return {"read": answer.read, "cached": answer.cached, "written": answer.written, "ttft": round(answer.ttft, 4),
            "write_speed": round(answer.write_speed, 2), "read_speed": round((answer.read - answer.cached) / answer.ttft, 1)}


def together(target, requests, prompt_tokens, write_tokens, timeout=600):
    """`requests` at the same moment. The total speed counts all written tokens, from the start to the last end."""
    prompts = [make_prompt(prompt_tokens) for _ in range(requests)]
    start = time.perf_counter()
    with ThreadPoolExecutor(requests) as pool:
        answers = list(pool.map(lambda prompt: ask(target, prompt, write_tokens, timeout), prompts))
    seconds = time.perf_counter() - start
    return {"seconds": round(seconds, 3), "written": sum(a.written for a in answers),
            "total_speed": round(sum(a.written for a in answers) / seconds, 2),
            "median_write_speed": round(statistics.median(a.write_speed for a in answers), 2),
            "slowest_ttft": round(max(a.ttft for a in answers), 4)}
