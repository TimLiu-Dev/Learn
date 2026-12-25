# Practice with a real model

Small programs for lessons 0001 to 0024. Everything here runs in a terminal, from the course folder.

## Setup, once

You need Python 3.11 or newer. `python3 --version` on a Mac often shows an older one. Homebrew's version is `python3.11`.

```bash
cd "Coding Agent"
python3.11 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Then choose a model and fill in `.env`:

- **On your Mac, free.** oMLX is already installed. Run `omlx start`, copy the key from its settings, and choose the name of a model that you have.
- **Hosted, paid per token.** Create a key in the provider's console and set a spending limit before the first call.

Never put a key in code, in Git or in an Android app. `.env` is in `.gitignore`.

```bash
python practice/check_setup.py
```

In every new terminal, run `source .venv/bin/activate` first.

## The programs

| Lesson | File | Your part |
|---|---|---|
| 0002 | `warmup.py` | Five functions. `pytest practice/test_warmup.py` checks them |
| 0003 | `tokens.py` | Guess, run, add your own samples |
| 0004 | `hello.py` | Three changes, described at the top of the file |
| 0005 | `stream_server.py` | Run it, stop curl in the middle, watch the server |
| 0006 | `extract.py` | Add a field, find a report that breaks it |
| 0007 | `tool_call.py` | Add the tool `read_note` |
| 0008 | `agent_loop.py` | Write the loop |
| 0021, 0022 | [`training/`](training/README.md) | Train two small models. It has its own environment |
| 0023 | `measure_serving.py` | Measure two of your models |
| 0024 | `describe_image.py` | Compare with what you see |

A local model is smaller than a hosted one. It makes more mistakes, and that is useful here: you learn to handle them.
