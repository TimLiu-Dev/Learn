"""Turn a message into a task as JSON, check it, and let the model repair its mistakes.

    pip install -r requirements.txt
    python test_extract.py                      your code
    ANSWER=solution python test_extract.py      the answer
    python extract.py                           ten real messages with your model
"""
import json
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

sys.path.insert(0, str(next(p for p in Path(__file__).resolve().parents if p.name == "practice")))
from llm import chat

HERE = Path(__file__).resolve().parent
SCHEMA = {
    "type": "object",
    "properties": {
        "title": {"type": "string", "minLength": 3, "maxLength": 60},
        "quote": {"type": "string", "description": "The exact words from the message that give the time. Empty if there is no time."},
        "minutes": {"type": ["integer", "null"], "minimum": 1, "maximum": 480, "description": "null if the message gives no time"},
        "level": {"enum": ["easy", "medium", "hard", None], "description": "null if the message says nothing about it"},
    },
    "required": ["title", "quote", "minutes", "level"],
    "additionalProperties": False,
}
RULES = f"Turn the message into one task. Answer only with JSON that matches this schema:\n{json.dumps(SCHEMA)}"


class GaveUp(Exception):
    """No valid answer after the last try."""


def check(task, message):
    """Return a list of errors as sentences. An empty list means: accepted.

    First the schema: Draft202012Validator(SCHEMA).iter_errors(task) gives objects with .json_path and .message.
    If the schema is fine, two rules that a schema cannot express:
    - `quote` must stand in the message, word for word.
    - `minutes` is null exactly when `quote` is empty.
    """
    # TODO
    raise NotImplementedError("check")


def ask_json(ask, messages, check, max_tries=3):
    """ask(messages) returns the text of the model. Return (data, number of tries), or raise GaveUp.

    After a bad answer, send it back together with the list of errors.
    """
    # TODO: this is the function from the lab. A fence (```json) around the JSON is not an error.
    raise NotImplementedError("ask_json")


if __name__ == "__main__":
    first = repaired = failed = right = 0
    cases = json.loads((HERE / "messages.json").read_text())
    for case in cases:
        messages = [{"role": "system", "content": RULES}, {"role": "user", "content": case["text"]}]
        try:
            task, tries = ask_json(lambda m: chat(m, max_tokens=2000, reasoning_effort="low").text, messages, lambda t: check(t, case["text"]))
        except GaveUp as error:
            failed += 1
            print(f"GAVE UP  {case['text'][:60]}\n         {error}")
            continue
        first += tries == 1
        repaired += tries > 1
        ok = (task["minutes"], task["level"]) == (case["minutes"], case["level"])
        right += ok
        print(f"{'right' if ok else 'WRONG':8} tries {tries}  {json.dumps(task, ensure_ascii=False)}")
    print(f"\nAccepted at the first try: {first}, after a repair: {repaired}, given up: {failed}. Right values: {right} of {len(cases)}")
