# Project 1: Docs Assistant

A server that answers questions about the handbook of Fernhill. Fernhill is an invented company. The answers name their sources, respect who may read what, and say "I don't know" when the handbook has no answer.

The folder is complete except for the parts marked `TODO`. The tests say what each part must do.

| Milestone | Your part | Lesson | Test |
|---|---|---|---|
| 1 | `assistant/chunk.py`: split pages | 0009 | `pytest tests/test_m1.py` |
| 2 | `assistant/store.py`: save, vector search | 0010 | `pytest tests/test_m2.py` |
| 3 | `assistant/store.py` word search, `assistant/search.py` | 0011 | `pytest tests/test_m3.py` |
| 4 | `assistant/answer.py`: sources, "I don't know" | 0012 | `pytest tests/test_m4.py` |
| 5 | `evals/run_eval.py`: grades. Add your own questions | 0013, 0014, 0016 | `pytest tests/test_m5.py` |
| 6 | `assistant/trace.py`, `assistant/api.py` | 0005, 0017 | `pytest tests/test_m6.py` |
| 7 | `evals/release_check.py`, `Dockerfile` | 0018 | `pytest tests/test_m7.py`. It reads the Dockerfile but does not build it |
| 8 | `assistant/limit.py`, then a public address | 0019 | `pytest tests/test_m8.py` |

Milestone 6 needs milestone 4. Lesson 0005 prepares it, and `practice/stream_server.py` is a small version of the same server.

## Run it

Use the environment of the course ([practice/README.md](../../practice/README.md)). Then, in this folder:

```bash
python -m assistant.ingest                        # after milestone 2. The first run downloads a small embedding model
python -m assistant.store "What does level 3 earn?" all finance   # after milestone 2: search as a member of two groups
python -m assistant.search "What does FH-4012 mean?"             # after milestone 3: compare both searches
python -m assistant.answer "When do we stop a rollout?"   # after milestone 4
python evals/run_eval.py --search-only            # after milestones 3 and 5
python evals/run_eval.py                          # with the real model
uvicorn assistant.api:app --port 8200             # after milestone 6, then open http://127.0.0.1:8200
python -m assistant.trace                         # times and cost of your requests
```

PostgreSQL starts by itself. Its files are in `~/.cache/ai-course/`. If you delete that folder, run the first command again. To use another server, set `DATABASE_URL`.

## Put it online

Lesson 0019 explains each step and its costs. The settings of the container:

| Variable | Value |
|---|---|
| `DATABASE_URL` | a PostgreSQL server with the extension `vector` |
| `COURSE_API_KEY`, `COURSE_MODEL` | a hosted model. A server on the internet cannot reach the model on your Mac |
| `QUESTIONS_PER_DAY` | the limit for all users together, for example 100 |
| `TRACE_FILE` | `-` prints the traces, so that the platform keeps them |

## Make it yours

The tests are the minimum. For your portfolio, do these too:

1. Add at least ten questions of your own to `evals/questions.jsonl`. Include two that you expect to fail.
2. Save your first full run as `evals/baseline.json`. Change one thing, run again, and compare with `evals/release_check.py`.
3. Replace the Fernhill pages with documents that you may publish, for example the documentation of an open source library.
4. Write a page about your decisions: what you measured, what you changed, what still fails.

`docs/community-tips.md` contains an attack on purpose. `docs/salary-bands.md` is only for the group `finance`. `docs/release-process-2024.md` is outdated.

Not included: real logins (anyone can choose "Finance" in the demo, so never use real documents with it), deleting personal data, load tests, and more than one server.
