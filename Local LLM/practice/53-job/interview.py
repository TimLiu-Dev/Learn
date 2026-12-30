"""Practise with your own model. It checks your answer against a fixed list of points.

    python3.11 interview.py                 one random question
    python3.11 interview.py --topic serving
"""
import argparse
import json
import random
import sys
import time
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE.parent))
from llm import chat  # noqa: E402

RULES = """You check an interview answer against a list of points.
A point counts only if the answer really says it, in any words. Do not help the candidate.
Reply only with JSON: {"points": [{"said": true or false, "quote": "words of the answer, or empty"}], "follow_up": "one hard question about something that the candidate said"}
The list "points" has one entry for each point, in the same order."""


def check(question, points, answer):
    numbered = "\n".join(f"{n}. {point}" for n, point in enumerate(points, 1))
    reply = chat([{"role": "system", "content": RULES},
                  {"role": "user", "content": f"Question: {question}\n\nPoints:\n{numbered}\n\nAnswer of the candidate:\n{answer}"}],
                 temperature=0, max_tokens=4000).text
    result = json.loads(reply[reply.index("{"):reply.rindex("}") + 1])
    if len(result["points"]) != len(points):
        raise ValueError("the model did not check every point")
    for point in result["points"]:  # a quote that is not in the answer proves nothing
        point["said"] = point["said"] is True and bool(point["quote"]) and point["quote"].lower().strip(' ."') in answer.lower()
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--topic")
    topic = parser.parse_args().topic
    questions = [q for q in json.loads((HERE / "questions.json").read_text()) if topic in (None, q["topic"])]
    if not questions:
        sys.exit("No question has this topic.")
    item = random.choice(questions)
    print(f"\n{item['question']}\n\nSpeak your answer aloud first. Then type it, and finish with an empty line.\n")
    start, lines = time.time(), []
    while line := input():
        lines.append(line)
    try:
        result = check(item["question"], item["points"], " ".join(lines))
    except (ValueError, KeyError, TypeError) as error:
        sys.exit(f"The model gave no usable check ({error}). Try again.")
    for point, checked in zip(item["points"], result["points"]):
        print(("said     " if checked["said"] else "MISSING  ") + point)
    print(f"\nTime: {time.time() - start:.0f} s\nThe next question could be: {result['follow_up']}")
    print("\nThe model can be wrong. Read the missing points yourself.")
