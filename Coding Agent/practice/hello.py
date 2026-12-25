"""Lesson 0004. Your first call to a real model:  python practice/hello.py

Then change this file, one step at a time:
1. Set max_tokens to 20 and look at the stop reason.
2. Make it a chat: ask in a loop with input(), keep the history, and print the input tokens after each turn.
3. Stop the model server and run it again. Show a friendly sentence instead of the long error text.
"""

from model import MODEL, client, text_of

history = [{"role": "user", "content": "What does an Android ViewModel do? Answer in two sentences."}]
reply = client.messages.create(
    model=MODEL,
    max_tokens=4000,
    system="You help a junior Android developer.",
    messages=history,
)
print(text_of(reply))
print(f"[{reply.stop_reason}, {reply.usage.input_tokens} tokens in, {reply.usage.output_tokens} out]")
