# Project 2: Micro-Coder

A small coding agent without a framework. It gets a broken project, finds the cause, repairs it and proves it with the tests. Then you measure how often it succeeds.

The folder is complete except for the parts marked `TODO`. The text in each function says what it must do.

| Milestone | Your part | Lesson | Test |
|---|---|---|---|
| 1 | `microcoder/tools.py`: `Workspace.path`, `read_file`, `search` | 0028, 0029 | `pytest tests/test_m1.py` |
| 2 | `microcoder/tools.py`: `edit_file` | 0031 | `pytest tests/test_m2.py` |
| 3 | `microcoder/tools.py`: `shorten`, `run_command` | 0032 | `pytest tests/test_m3.py` |
| 4 | `microcoder/policy.py` | 0033 | `pytest tests/test_m4.py` |
| 5 | `microcoder/agent.py`: `run_tool`, `run_agent` | 0007, 0008, 0034 | `pytest tests/test_m5.py` |
| 6 | `microcoder/bench.py`: `grade`, `summary` | 0036, 0040 | `pytest tests/test_m6.py` |

Do them in this order. The tests need no model.

## Run it

Use the environment of the course ([practice/README.md](../../practice/README.md)). Then, in this folder, after milestone 5:

```bash
python -m microcoder.cli tasks/bookings/project "$(cat tasks/bookings/task.md)"
```

The agent works on a copy in `runs/`. It asks before each change, prints each step, and shows the difference at the end. After milestone 6:

```bash
python -m microcoder.bench                   # ten tasks, once
python -m microcoder.bench --trials 3        # for a real measurement
```

Each trial gets a file in `runs/`, and `report.json` has the summary. With a hosted model this costs money. Try one task first: `python -m microcoder.bench slugify`.

## The tasks

Each folder in `tasks/` has four parts: `task.md` for the agent, `project/` with the bug and some visible tests, `hidden/` with the tests that decide, and `reference/` with one possible repair. A test checks that the hidden tests fail before the repair and pass after it. The agent never sees `hidden/` or `reference/`. Do not read `reference/` before you have seen what your agent does.

The projects are small, and models solve many of them. Add harder ones from your own work. A task that always succeeds teaches you nothing about your agent.

## What protects you, and what does not

- The policy keeps the agent inside the workspace, away from secrets, and away from the tests.
- On a Mac, the tests run without network and cannot write outside the workspace (`sandbox-exec`). They can still read most of your files. Apple calls this tool deprecated.
- On Linux and Windows there is no sandbox here. Use a container.
- The tests run code that the agent wrote, and this code can change any file of the workspace, also the tests. So the measurement uses fresh hidden tests, and you should read the difference before you believe a repair.
- So: use only projects that you trust.
