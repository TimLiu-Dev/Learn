"""Lesson 0007. One tool call, step by step:  python practice/tool_call.py "How many words are in: to be or not to be?" """

import json
import sys

from model import MODEL, client, text_of

TOOLS = [{
    "name": "word_count",
    "description": "Count the words of a text exactly. Use it whenever a number of words is needed.",
    "input_schema": {"type": "object", "properties": {"text": {"type": "string"}}, "required": ["text"], "additionalProperties": False},
}]


def word_count(text: str) -> str:
    return str(len(text.split()))


RUN = {"word_count": word_count}
# TODO: add the tool read_note(name). It reads practice/notes/<name>. It must refuse "../model.py".

question = " ".join(sys.argv[1:]) or "How many words are in: to be or not to be?"
messages = [{"role": "user", "content": question}]
for _ in range(6):
    reply = client.messages.create(model=MODEL, max_tokens=4000, tools=TOOLS, messages=messages)
    messages.append({"role": "assistant", "content": reply.content})
    if reply.stop_reason != "tool_use":
        print("Model:", text_of(reply))
        break
    results = []
    for block in reply.content:
        if block.type != "tool_use":
            continue
        print(f"The model asks for {block.name} with {json.dumps(block.input)}")
        try:
            content, failed = RUN[block.name](**block.input), False
        except Exception as error:
            content, failed = f"{type(error).__name__}: {error}", True
        print(f"  result: {content[:200]}")
        results.append({"type": "tool_result", "tool_use_id": block.id, "content": content, "is_error": failed})
    messages.append({"role": "user", "content": results})
