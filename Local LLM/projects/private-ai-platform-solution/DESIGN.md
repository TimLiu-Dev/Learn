# Design: private AI platform

## 1. Problem and limits
A company with 10 to 50 people wants AI help with internal documents. The texts may not leave its machines. Some documents are only for some people.
Not a goal: hundreds of users, other companies as customers, training, a public web address.

## 2. Promises
| Promise | How it is checked |
|---|---|
| 95% of the chats get their first token in 2 seconds at 1 request per second | `tools/load.py --rate 1 --first 2` |
| A person never gets a text from a document that they may not read, and neither does the model that works for them | `tests/test_m2_documents.py`, `test_m4_worker.py`, two cases in `release/` that must pass |
| `kill -9` of the worker loses only the unfinished step | `test_kill`, `test_kill_between_the_team_and_the_board` |
| Nothing is published without the yes of a person to exactly this text | `test_yes`, `test_a_wish_needs_a_new_decision` |

## 3. Decisions
| Decision | Why | What else was possible |
|---|---|---|
| Rights are applied inside the search, before the ranking | A filter afterwards leaves holes in the list, and shows that something is hidden | One index for each group: safer and simpler to explain, but documents of several groups are stored twice |
| A job works in a folder with copies of the allowed documents | The agents have no way to a forbidden file, also if a document tells them to look for it. The texts stay the same during the job | Check rights in every tool: one forgotten check is a leak |
| Web and worker are two processes | A crash of a long job does not stop the chat | One process: less to start, but one failure for all |
| The board is a table in SQLite | One machine, few jobs, and one transaction is enough | Postgres with `SKIP LOCKED`, or Temporal: when there is a second machine |
| One worker, protected by a file lock | There is one GPU. The system frees the lock after a kill, so there is no time limit to choose | A lease with a time limit: needed for several workers |
| People and team have separate places at the same model server | A job with many calls cannot fill the queue of the chat | Priorities in the server: vLLM can do it, oMLX was not checked |
| All model calls go through the gateway | One place for limits, metrics and fallback | Direct calls: faster by a millisecond, invisible in the numbers |
| Answers from documents are not streamed | Code checks the quotes first | Stream, and mark wrong quotes later: people have read them by then |

## 4. Threats
| Threat | What stops it | What does not |
|---|---|---|
| A document gives orders to the model | It has only texts that this person may read, no tool with an effect, and a person approves each publication | The answer can still be wrong. The person must look at the source |
| A lost iPad | Each device has its own key: delete it from `platform.toml` and restart | Somebody who has the open iPad can use it until then |
| Somebody in the same network | Only Tailscale reaches the platform. Everything listens on 127.0.0.1 | A program on the same machine can call the model server directly |
| Text of a model runs as code in the page | `textContent` and a content security policy | |
| A very large request to `/api` | Not stopped before it is read. Only people with access to the network can send it | Put a proxy with a size limit in front |

## 5. Known limits
- New or changed documents need a restart of `web`. A removed right counts at once for search and open jobs, but a finished report stays readable for its owner.
- `data/` holds texts of all documents without encryption. Use an encrypted disk, and decide how long you keep it. No backup is included.
- The button Stop does not stop a question about documents on the server: the model finishes it and keeps one place until then.
- A kill in the last moment of a job can leave its copies of documents in `data/work/`.
- Keys have no end date. There is no sign-in with a company account.
- The model server may keep prompts of different people in one cache. A person who measures times exactly could guess that a text was asked before. This was not examined.
- One machine: if it is off, everything is off.

## 6. Measurements
29 December 2026, MacBook Pro M5 Max 128 GB, oMLX 0.8.7, Qwen4-35B-A3B oQ8e, thinking off, 100 tokens for each answer, short prompts, one run of 15 to 20 seconds:

| Places for people | Requests per second | Good | Refused | First token, p95 |
|---|---|---|---|---|
| 4 | 1 | 15 of 15 | 0 | 0.13 s |
| 4 | 2 | 25 of 30 | 5 | 0.21 s |
| 4 | 4 | 29 of 60 | 31 | 0.22 s |
| 8 | 2 | 38 of 40 | 2 | 0.40 s |
| 8 | 4 | 45 of 80 | 35 | 0.33 s |

Release cases: 7 of 12 in the first run, 11 of 12 in the second. Between them, two checks changed, not the model: numbers may now come from the question and the named passages, and the case `unknown-offline` accepts "there is no date" (with the old case: 10 of 12). The case that failed had a right answer with numbers from a passage that it did not name. Not measured: long prompts, chat during a team job, more than 20 seconds, a GPU.

Drill with the fake server, 3 requests per second: after 10 seconds of errors, the service was good 3 seconds after the repair. After 10 seconds without an answer, it refused everybody for the rest of the test, because four hanging requests held all places until `first_token_timeout` (60 s). Open: choose a shorter limit and run the drill again.

## 7. Cost and decision
Open: fill in `decision.md` of Lesson 51 with your own load.

## 8. What changes for 1,000 people
Postgres instead of SQLite, several workers with leases, accounts from the company directory, limits in Redis, vLLM on several GPUs behind the same gateway config, rights from the system that owns the documents.
