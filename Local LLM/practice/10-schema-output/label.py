"""Force one of three labels, with a server that has no grammar support.

The idea is a token mask by hand: ask the server for the token numbers of the labels,
and add a large bonus to exactly these tokens. One token is allowed, so the answer is a label.

    python label.py "The app closes when I rotate the phone."
"""
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from llm import _open, chat, models

LABELS = ["bug", "feature", "question"]
model = os.environ.get("LLM_MODEL") or models()[0]


def token_of(word):
    with _open("/tokenize", {"model": model, "prompt": word, "add_special_tokens": False}) as response:
        tokens = json.load(response)["tokens"]
    if len(tokens) != 1:
        raise SystemExit(f"{word!r} has {len(tokens)} tokens in this model. This trick needs labels with one token.")
    return str(tokens[0])


message = sys.argv[1] if len(sys.argv) > 1 else "The app closes when I rotate the phone."
# Ask for the form that you force. Without the second sentence the forced label is often wrong.
prompt = f"Is this message a bug, a feature or a question? Answer with one word in small letters.\n\n{message}"
free = chat(prompt, model, max_tokens=40, reasoning_effort="off")
forced = chat(prompt, model, max_tokens=1, reasoning_effort="off", logit_bias={token_of(word): 100 for word in LABELS})
print(f"free:   {free.text!r}\nforced: {forced.text!r}")
