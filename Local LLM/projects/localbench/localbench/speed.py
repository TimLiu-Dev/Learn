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
    """Measure one request. Return a dictionary with these keys:

    read, cached, written, ttft, write_speed, and
    read_speed = prompt tokens that were not in the cache, divided by ttft.
    """
    raise NotImplementedError("single")


def together(target, requests, prompt_tokens, write_tokens, timeout=600):
    """Send `requests` prompts at the same moment, one thread for each. Every prompt is a new one.

    Return: seconds (from the start until the last request ends), written (all tokens together),
    total_speed (written / seconds), median_write_speed, slowest_ttft.
    """
    raise NotImplementedError("together")
