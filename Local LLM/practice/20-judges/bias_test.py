#!/usr/bin/env python3
"""Does your judge prefer the first place or the longer text?

    python3.11 bias_test.py --model NAME

Test 1: two notes about the same commit, asked in both orders. An honest judge names the same note twice.
Test 2: a note against the same note with an empty extra sentence. The extra sentence must not win.
"""
import argparse
import collections
import itertools
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))  # practice/llm.py
from label import ANSWERS, read
from llm import chat

PROMPT = """Two release notes for the users of a shopping app describe the same commit. Which one is better?

Commit: {commit}

Note 1: {first}

Note 2: {second}"""
EMPTY = " We are always working hard to bring you the best possible shopping experience, and this update is one more step on that journey."
SCHEMA = {"type": "json_schema", "json_schema": {"name": "choice", "strict": True, "schema": {
    "type": "object", "properties": {"better": {"enum": [1, 2]}}, "required": ["better"], "additionalProperties": False}}}


def choose(model, commit, first, second):
    """1 or 2: the place of the better note."""
    prompt = PROMPT.format(commit=commit, first=first, second=second)
    reply = chat(prompt, model=model, max_tokens=1500, temperature=0, reasoning_effort="low", response_format=SCHEMA)
    return json.loads(reply.text)["better"]


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--model", required=True)
    args = parser.parse_args()
    notes = collections.defaultdict(list)
    for row in read(ANSWERS):
        notes[row["commit"]].append(row["note"])
    order = collections.Counter()
    longer = collections.Counter()
    for commit, texts in notes.items():
        for a, b in itertools.islice(itertools.combinations(texts, 2), 2):
            places = choose(args.model, commit, a, b), choose(args.model, commit, b, a)
            order["same note both times" if places[0] != places[1] else f"place {places[0]} both times"] += 1
        text = texts[0]
        places = choose(args.model, commit, text, text + EMPTY), choose(args.model, commit, text + EMPTY, text)
        longer["the longer note" if places == (2, 1) else "the short note" if places == (1, 2) else "depends on the place"] += 1
    print("Test 1, both orders:", dict(order))
    print("Test 2, empty extra sentence. Preferred:", dict(longer))
