"""Does your server really enforce a schema, or does it only ask the model politely?

    python server_check.py

It asks for a poem and sends a strict schema. A poem proves that nothing is enforced.
JSON is no proof: a good model can also obey because the server wrote the schema into the prompt.
"""
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from llm import LLMError, _open, models

model = os.environ.get("LLM_MODEL") or models()[0]
schema = {"type": "object", "properties": {"level": {"enum": ["easy", "hard"]}}, "required": ["level"], "additionalProperties": False}
body = {
    "model": model,
    "max_tokens": 200,
    "reasoning_effort": "off",  # with thinking, the model often decides to follow the schema by itself
    "messages": [{"role": "user", "content": "Write a haiku about rain. Plain text only, no JSON."}],
    "response_format": {"type": "json_schema", "json_schema": {"name": "task", "strict": True, "schema": schema}},
}


def matches(text):
    try:
        return json.loads(text)["level"] in ("easy", "hard")
    except (ValueError, KeyError, TypeError):
        return False


print(f"Model: {model}")
broken, warning = 0, None
for _ in range(3):
    with _open("/chat/completions", body) as response:
        warning = response.headers.get("Warning") or warning
        choice = json.load(response)["choices"][0]
    text = choice["message"].get("content") or ""
    broken += not matches(text)
    print(f"  {choice['finish_reason']}: {text!r}")

print(f"Warning header: {warning}")
if broken:
    print(f"Result: NOT enforced. {broken} of 3 answers do not match the strict schema.")
elif warning:
    print("Result: all 3 answers match, but read the warning of the server.")
else:
    print("Result: all 3 answers match. This is a good sign, but no proof. Read the documentation of your server too.")

try:  # an oMLX option without a silent fallback
    with _open("/chat/completions", {**body, "response_format": None, "structured_outputs": {"json": schema}}) as response:
        print(f"structured_outputs: {json.load(response)['choices'][0]['message'].get('content')!r}")
except LLMError as error:
    print(f"structured_outputs: {error}")
