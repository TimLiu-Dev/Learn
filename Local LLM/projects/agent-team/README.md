# Agent team: starting point

You build a small team of local agents that answers questions about a folder of documents and writes a report. The guide is Lesson 40: `lessons/0040-project-2-local-agent-team.html`. Every function that you must write has a description. Most of them raise `NotImplementedError`. Four parts in `team.py` work, but they are too simple: search for `TODO`.

## Start

    cp -R projects/agent-team ~/code/agent-team     # your own Git repository, outside the course
    cd ~/code/agent-team && git init
    python3.11 -m venv .venv && source .venv/bin/activate
    pip install -e '.[dev]'
    pytest                                          # 2 tests pass, 59 fail

## Files

| File | Milestone | What you write |
|---|---|---|
| `team.toml`, `agent_team/config.py`, `__main__.py` | | finished: read them first |
| `agent_team/llm.py`, `loop.py`, `prompts.py` | | finished: the client, the loop from Lesson 27, all instructions |
| `agent_team/pool.py` | 1 | copy your class from Lesson 37 |
| `agent_team/files.py` | 1 | the sandbox: the only door to the disk |
| `agent_team/budget.py` | 2 | one budget for all agents, and the trace |
| `agent_team/team.py` | 3, 4, 5 | the nodes of the graph. The edges and the class `Team` are finished |
| `agent_team/evaluate.py` | 6 | judge answers and compare at equal tokens. Running and printing are finished |
| `tests/fake_server.py` | | finished: a model server without a model |
| `tasks/` | 7 | invented documents and 12 questions, later your own |

Run one milestone: `pytest tests/test_m1_files.py -x`. The option `-x` stops at the first failure.

## Before you publish

Replace this file with a README for a stranger: what the team does, how to start it in three commands, the table from your evaluation, what went wrong, and what the sandbox does not protect. Do not publish `runs/`: it contains text from your documents.
