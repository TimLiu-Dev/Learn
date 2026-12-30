# Private AI platform

One address for a small company: chat with a local model, answers from documents that each person may read, and an agent team that writes reports and asks before it publishes them.

*This is the complete answer of the final project (Lesson 52 of a course). If you publish your own version, write this page new, with your numbers.*

```
Mac, iPad ── HTTPS (Tailscale) ──► web :9000                                     worker (own process)
                                    ├─ page, chat ──► gateway ──► model server ◄── gateway ◄── agent team
                                    ├─ /api/ask ───► search with rights ─► gateway               │
                                    └─ /api/jobs ──► board (SQLite) ◄────────────────────────────┘
                                   metrics :9100 ──► Prometheus            traces ──► Phoenix
```

On one MacBook (M5 Max, Qwen4-35B-A3B), 15 of 15 chats at 1 request per second got their first token in 0.2 seconds. The conditions and the rate at which it breaks are in `DESIGN.md`, part 6.

## Start it without a GPU

Install Project 2 and this project into one environment. The demo uses a fake model server, so the answers have no sense, but every part is real.

    python3.11 -m venv .venv && source .venv/bin/activate
    pip install -e ../agent-team-solution -e '.[dev]'
    bash demo.sh                # prints two keys; open http://127.0.0.1:9000

`pytest` runs all tests in about half a minute, also without a model.

## Start it with a model

    pip install -e '.[mac]'     # the embedding model, only for a Mac
    python -m private_ai init --model-url http://localhost:8000/v1 --model NAME
    python -m private_ai web
    set -a; source .env; set +a; python -m private_ai worker      # in a second terminal

Who may read what is in `documents/access.json`: the start of a path, and the people. A document without a rule is closed.

## Read the code in this order

| File | What it decides |
|---|---|
| `platform.example.toml` | everything that changes between machines |
| `private_ai/access.py` | who may read what. The only place |
| `private_ai/app.py` | the public paths |
| `private_ai/documents.py`, `model.py` | search with rights, and the only way to a model |
| `private_ai/jobs.py`, `worker.py` | long jobs that survive a kill |
| `private_ai/parts/` | the programs of earlier lessons |
| `tests/` | one file for each promise of `DESIGN.md` |

## Limits

`DESIGN.md` has the decisions, the threats and what is not protected. The short form: one machine, one worker, no accounts, no backup. The Docker image and the Kubernetes files were checked, but they never ran.
