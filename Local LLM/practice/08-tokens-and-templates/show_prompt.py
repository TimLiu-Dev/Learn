"""Show the exact text that your model receives. Works with oMLX and vLLM, which have /tokenize and /detokenize.

    python show_prompt.py "Hi"
    python show_prompt.py "Hi" --system "Be brief."
    python show_prompt.py "Hi" --kwargs '{"reasoning_effort": "off"}'
    python show_prompt.py "Hi" --tokens

Settings: LLM_BASE (default http://localhost:8000/v1) and LLM_MODEL.
"""
import argparse
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from llm import _open, models

parser = argparse.ArgumentParser()
parser.add_argument("text")
parser.add_argument("--system")
parser.add_argument("--kwargs", type=json.loads, default={}, help="JSON for chat_template_kwargs")
parser.add_argument("--tokens", action="store_true", help="show the pieces too")
args = parser.parse_args()


def post(path, body):
    with _open(path, body) as response:
        return json.load(response)


model = os.environ.get("LLM_MODEL") or models()[0]
messages = [{"role": "system", "content": args.system}] if args.system else []
messages.append({"role": "user", "content": args.text})

result = post("/tokenize", {"model": model, "messages": messages, "chat_template_kwargs": args.kwargs, "return_token_strs": True})
alone = post("/tokenize", {"model": model, "prompt": args.text, "add_special_tokens": False})
print(post("/detokenize", {"model": model, "tokens": result["tokens"]})["prompt"])
print(f"\n--- {result['count']} tokens. Your text alone: {alone['count']}. Model: {model}")
if args.tokens:
    print(result["token_strs"])
