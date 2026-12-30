# Private AI platform: starting point

You join your earlier work into one system. The guide is Lesson 52: `lessons/0052-project-3-private-ai-platform.html`. You do not write a new gateway, search or team. You write the parts between them. Every function that you must write has a description and raises `NotImplementedError`.

## Start

    cp -R projects/private-ai-platform ~/code/private-ai-platform     # your own Git repository, outside the course
    cd ~/code/private-ai-platform && git init
    python3.11 -m venv .venv && source .venv/bin/activate
    pip install -e ~/code/agent-team -e '.[dev]'      # Project 2 first. No own version? projects/agent-team-solution
    pytest                                            # 13 tests pass, all others fail

## Files

| File | Milestone | What you write |
|---|---|---|
| `DESIGN.md` | 0, 8 | the design, before the code |
| `private_ai/parts/` | 1 | finished copies from the lessons. Replace them with your own |
| `private_ai/access.py` | 1, 4 | who may read what |
| `private_ai/app.py` | 1, 2, 3 | four of the public paths |
| `private_ai/model.py`, `documents.py` | 2 | the way to a model, and search with rights |
| `private_ai/jobs.py` | 3, 5 | the board for long jobs |
| `private_ai/worker.py` | 4 | what to do next, also after a kill |
| `tools/load.py` | 5 | when is a request good? |
| `release/run_cases.py`, `cases.jsonl` | 7 | when is an answer right? And your own cases |
| `deploy/kubernetes/platform.yaml` | 7 | four TODOs |
| `config.py`, `__main__.py`, `fake_model.py`, `web/`, `tests/`, `deploy/` | | finished: read them |

Run one milestone: `pytest tests/test_m1_address.py -x`. The option `-x` stops at the first failure.

## Before you publish

Replace this file with a README for a stranger. Do not publish `platform.toml`, `.env`, `data/` or `published/`: they hold keys, names of people and texts of documents. Git ignores them; look with `git status --ignored`.
