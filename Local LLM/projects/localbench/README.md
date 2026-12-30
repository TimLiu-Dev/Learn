# LocalBench: starting point

You build a command-line tool that measures models on your own machines. The guide is Lesson 22: `lessons/0022-project-1-localbench.html`. Every function that you must write has a description and raises `NotImplementedError`.

## Start

    mkdir -p ~/code
    cp -R projects/localbench ~/code/localbench     # your own Git repository, outside the course
    cd ~/code/localbench && git init
    python3.11 -m venv .venv && source .venv/bin/activate
    pip install -e '.[dev]'
    pytest tests/test_config_and_cli.py             # passes from the start

## Files

| File | Milestone | What you write |
|---|---|---|
| `localbench/__main__.py`, `config.py` | | finished: read them first |
| `localbench/client.py` | 1 | `ask`: one streamed request with exact times |
| `localbench/store.py` | 2 | save, read and continue after a crash |
| `localbench/speed.py`, `runner.py` | 3 | long prompts, parallel requests, the main loop |
| `localbench/graders.py`, `quality.py` | 4 | your graders from Lesson 19, cases |
| `localbench/stats.py`, `report.py` | 5 | your functions from Lesson 20, the summary |
| `tests/fake_server.py` | | finished: a model server without a model |

Run one milestone: `pytest tests/test_m1_client.py -x`. The option `-x` stops at the first failure.

## Before you publish

Replace this file with a README for a stranger: what the tool does, how to start it in three commands, one picture or table from your report, what it does not measure, and the versions that you tested. `projects/localbench-solution/README.md` shows one possible form. Write your own text.
