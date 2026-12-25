"""Lesson 0001. Checks your setup:  python practice/check_setup.py"""

import sys

if sys.version_info < (3, 11):
    sys.exit("You need Python 3.11 or newer. Did you activate the environment? source .venv/bin/activate")

import anthropic

from model import MODEL, client, text_of

print(f"Python {sys.version.split()[0]}, model {MODEL}, server {client.base_url}")
try:
    answer = client.messages.create(model=MODEL, max_tokens=2000, messages=[{"role": "user", "content": "Answer with one word: ready"}])
except anthropic.AuthenticationError:
    sys.exit("The server refused the key. Check COURSE_API_KEY in .env.")
except anthropic.NotFoundError:
    sys.exit(f"The server does not know the model {MODEL}. Check COURSE_MODEL in .env.")
except anthropic.APIConnectionError:
    sys.exit("No answer from the server. For the local model, run: omlx start")
print("The model says:", text_of(answer))
print(f"It read {answer.usage.input_tokens} tokens and wrote {answer.usage.output_tokens}. Your setup works.")
