# Project 3: AegisCoder

Six additions to your Micro-Coder, and a report that says which of them were worth it. This project uses the code of your Project 2 in the folder `micro-coder`. If that is not finished yet, run `export MICRO_CODER=../micro-coder-solution` first.

| Milestone | Your part | Lesson | Test |
|---|---|---|---|
| 1 | `repo_map.py`: `links`, `rank`, `draw` | 0030 | `pytest tests/test_m1.py` |
| 2 | `mcp_server.py` | 0038 | `pytest tests/test_m2.py` |
| 3 | `compact.py` | 0039 | `pytest tests/test_m3.py` |
| 4 | `worktrees.py` | 0042 | `pytest tests/test_m4.py` |
| 5 | `candidates.py` | 0043 | `pytest tests/test_m5.py` |
| 6 | `run_log.py` | 0044 | `pytest tests/test_m6.py` |
| 7 | your report, with `report.py` | 0046 | |

Milestone 1 uses nothing from Project 2, so you can do it directly after lesson 0030. The folder `micro-coder` must exist, but it does not have to be finished.

## Run it

```bash
python repo_map.py ~/path/to/an/android/project total Cart     # after milestone 1
python aegis.py run ../micro-coder/tasks/bookings/project "Two guests got the same room." --map
python aegis.py resume runs/20270301-101500                    # after a stop or a crash. Needs milestone 6
```

`aegis.py` works on a copy and writes every step to `log.sqlite` before it goes on. Stop it in the middle with `kill -9` and continue. Before milestone 6 is finished, add `--no-log`. To see milestone 3 at work, use the task `cart-total` with `--compact 4000 --no-log`. The smaller tasks do not reach this limit.

## The report

```bash
python report.py run none --trials 3
python report.py run map --trials 3
python report.py compare runs/none.json runs/map.json
```

The parts are `none`, `map`, `compact` and `attempts`. `--compact-at` is the limit in tokens. Do not set it below about 3,000: the rules, the tools and one file already fill that, and the agent would write a summary after every step.

The ten small tasks are too easy to show much. Add at least five larger ones from real repositories in the same format, and use `--tasks FOLDER`.

Two parts need another measurement. For the run log: stop ten runs at different moments, continue them, and count how many finish correctly. For worktrees: measure the time of two tasks one after the other and side by side.

## Ideas for later

- Kotlin projects. `run_tests` in Micro-Coder starts pytest. For Gradle you need another command, a longer time limit, write access to `~/.gradle`, and the reports from lesson 0035 instead of the raw log.
- A container instead of `sandbox-exec`.
