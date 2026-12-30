# Agent team

A small team of local agents answers questions about a folder of text documents and writes a short report with sources. It runs on your own machine with every server that speaks the OpenAI chat API and supports tools. It needs Python 3.11, LangGraph and SQLite.

    plan -> search (up to 4 at the same time) -> write -> check -> approve -> save

- Every fact of a search worker needs an exact quote. A program looks for it in the document and removes the fact if it is not there.
- The checker sees only the question, the report and the documents, not the work of the others.
- No agent has a tool that writes. The program saves the report. Outside the output folder it asks you first, and your "yes" is valid for exactly this text and this path.
- All agents share one budget for tokens and time.
- Each finished step is saved. After a crash, the run continues there.

## Start

    pip install -e .
    # write the address and the name of your model into team.toml
    python -m agent_team ask "Which services use Postgres?" --id postgres

More commands: `python -m agent_team --help`. The documents in `tasks/docs` are invented. Change `docs` in `team.toml` to use your own.

## Is the team better than one agent?

No, not for these questions. 12 questions, 3 runs each, 29 December 2026, Qwen4-35B-A3B at 8 bits on oMLX 0.8.7, thinking off, MacBook Pro M5 Max:

| System | Right | Stable tasks | Tokens, median | Seconds, median | Tokens for each right answer |
|---|---|---|---|---|---|
| team | 34 of 36 | 10 of 12 | 33,539 | 51 | 39,320 |
| single agent, once | 36 of 36 | 12 of 12 | 31,544 | 17 | 37,894 |
| single agent, same tokens | 36 of 36 | 12 of 12 | 35,228 | 20 | 43,809 |

Team against single agent, once: better in 0 tasks, worse in 2, equal in 10. p = 0.50, not clear.
Team against single agent, same tokens: better in 0 tasks, worse in 2, equal in 10. p = 0.50, not clear.
The checker repaired 2 wrong drafts and damaged 0 right ones, in 36 runs.

"Same tokens": the single agent tried again until it had used as many tokens as the team (at most 5 times), and the majority decided. Its first attempt always counts. In 15 of 36 pairs this one attempt already used more tokens than the team, once 8 times as many. In total this row used 18% more tokens than the team, so the comparison favours the single agent a little. The GPU also worked for other programs, so compare the seconds only roughly.

Both wrong answers of the team have the same reason: a worker had read the right documents, but its report did not reach the writer. Once the report was too long and was cut. Once the worker used its tokens for needless searches. The checker noticed both mistakes, but the writer never got its complaints: once the quotes were invented and the JSON was broken, once four files stood in one proof. The code changed a little after this evaluation (complaints without a proof now stand below the report, safer paths and trace). These changes were tested only with the fake server.

The questions are too easy to show an advantage of a team: the single agent was right every time, and all documents together have fewer than 10,000 tokens. Two earlier versions were changed after I read their traces: a worker that wrote a table instead of JSON gets a second try, and the single agent gets a last call for its answer. So these questions are no longer unseen for the prompts.

Raw data: `results/eval.jsonl`. A run that was killed with `kill -9` and continued: `results/killed.jsonl`.

## Limits

- The sandbox is a check in this program, not a wall from the operating system. It is enough while the only tools are list, search and read. Do not add a tool that runs commands without a real sandbox.
- A quote proves that the words are in the document. It does not prove that the conclusion is right.
- Requests that already run can go a little over the token limit. The time limit starts again with each process.
- A killed step runs again from its beginning. Its finished model calls count twice, because they were really used. A call that was running at the moment of the kill is missing in the trace, so the real cost is a little higher.
- `runs/` contains text from your documents.
- Tested on one Mac with one model. The second server in `team.toml` was tested only with fake servers.

## Tests

    pip install -e '.[dev]' && pytest

They use a fake model server and need no GPU. Two of them stop the program with `kill -9`.
