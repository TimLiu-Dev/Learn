# AegisOps

<!-- solution-only -->
> **This folder is the finished reference.** Build your own version in `../aegisops` first. Look here only after
> your tests pass, or after 45 minutes stuck on one function. The parts you write are between the marks
> `>>> your part` and `<<< end`.
<!-- /solution-only -->

One product for two invented customers, a logistics company and a health company. It takes in their messy orders,
answers questions from their own documents with sources, and lets a person approve refunds that an AI agent asks for.

You get the frame: tests, database schema, HTTP routes, a pretend customer ERP, the screen layout, and settings.
You write the parts that an interviewer will ask about.

## Start

You need [uv](https://docs.astral.sh/uv/getting-started/installation/), Node 22 or 24, and Docker for the last steps.
Tests do not need Docker: they start their own PostgreSQL.

```bash
uv sync
uv run pytest tests/test_m1_ingest.py     # fails: this is your first task
```

Copy this folder into its own Git repository and commit after every milestone. GitHub runs `.github/workflows/ci.yml`
only from the top folder of a repository.

## Milestones

The last column says when. In the study order, M8 comes shortly before M7, and E1 in two parts: its SQL comes before
E2, its search filter after. Read the docstring, write the
function, run the test. Unused imports are hints: remove those that
you did not need.

In CI, the tests for later milestones stay red. For AegisOps Core, change two lines in `.github/workflows/ci.yml`:
`uv run ruff check . --ignore F401` and `uv run pytest tests/test_m*.py tests/test_api.py`. Change them back at the end.

| | You write | Files | Test | After lesson |
|---|---|---|---|---|
| **M1** | Signature check, cleaning messy records | `services/ingest/hmac_guard.py`, `triage.py` | `test_m1_ingest.py` | 0005 |
| **M2** | Safe repeated writes, quarantine, replay | `services/ingest/store.py` | `test_m2_store.py` | 0007 |
| **M3** | Rate-limited sync that continues after a failure | `services/ingest/erp_client.py` | `test_m3_sync.py` | 0007 |
| **M4** | Login tokens, directory check, paged order list | `services/auth.py`, `orders.py` | `test_m4_auth_orders.py` | 0011 |
| **M5** | Chunking and hybrid search in one SQL statement | `services/rag_mcp/chunking.py`, `retrieval.py` | `test_m5_retrieval.py` | 0015 |
| **M6** | Model call, citation check, event stream | `services/rag_mcp/answer.py` | `test_m6_answer.py`, `test_api.py` | 0017 |
| **M7** | Search quality measured on the real system | `evals/metrics.py`, `run_evals.py` | `test_m7_evals.py` | 0019 |
| **M8** | Stream reader and screen state | `apps/workbench/src/sse.ts`, `chat.ts` | `npm test` | 0042 |

M1 to M8 are **AegisOps Core**. Finish them, then do lessons 0020 and 0021. The next part is **AegisOps Enterprise**:

| | You write | Files | Test | After lesson |
|---|---|---|---|---|
| **E1** | Permissions inside the search, row-level security | `retrieval.py`, `db/migrations/002_enterprise.sql` | `test_e1_isolation.py` | 0026 |
| **E2** | Safe SQL written by a model | `text2sql_guard.py`, `002_enterprise.sql` | `test_e2_sql_guard.py` | 0024 |
| **E3** | Approvals and an MCP server | `approvals.py`, `mcp_server.py` | `test_e3_approvals.py` | 0038 |
| **E4** | Judge agreement and red-team scoring | `evals/metrics.py`, `run_evals.py` | `test_e4_judge_redteam.py` | 0035 |
| **E5** | Cost and time of every model call | `telemetry.py`, `answer.py` | `test_e5_telemetry.py` | 0029 |
| **E6** | Locked-down Kubernetes files | `infra/k8s/` | `test_e6_infra.py` | 0028 |

`002_enterprise.sql` runs once per database. Tests always use a new one. For your local database, run
`docker compose down -v` after you change it. This deletes your local data.

## Run it

```bash
cp .env.example .env                                   # then set both webhook secrets
docker compose up -d db
uv run python -m devtools.dev_login setup              # makes a local key pair, once
uv run --env-file .env python -m devtools.dev_login seed
uv run --env-file .env uvicorn services.api:app --reload
```

Before M5, `seed` saves only the people. Run it again after M5, so that the documents are there too.

In other terminals:

```bash
uv run --env-file .env python -m devtools.send_webhook '{"erp_ref": "A-1", "gross_usd": "$50", "modified_epoch_ms": 1}'
uv run uvicorn devtools.mock_erp:app --port 8200       # the pretend ERP
uv run --env-file .env python -m devtools.sync_erp     # copy its orders
uv run --env-file .env python -m devtools.replay_quarantine acme_logistics
uv run --env-file .env python -m devtools.dev_login token acme_logistics ana
cd apps/workbench && npm install && npm run dev        # paste the token there
```

Ask a question from the terminal:

```bash
TOKEN=$(uv run --env-file .env python -m devtools.dev_login token acme_logistics ana)
curl -N localhost:8000/v1/copilot/query -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"question": "Who must approve a refund of $8,000?"}'
```

For live answers the API needs a model credential:

```bash
ant auth login   # or set ANTHROPIC_API_KEY, ant CLI: https://platform.claude.com/docs/en/cli-sdks-libraries/cli/quickstart
```

`.env` contains an empty `ANTHROPIC_API_KEY=` line. Delete that line when you sign in with `ant`. A container cannot see
this login: for `docker compose up`, put an API key into `.env`. The default model is
`claude-opus-5-6`, which requires 30-day data retention on Anthropic's side. Set `AEGIS_MODEL` to use another one, for
example the much cheaper `claude-haiku-5-5` while you practise.

After milestone E3, connect an AI client to the MCP server. This example uses Claude Code. The token is valid for 8 hours:

```bash
uv run --env-file .env python -m services.rag_mcp.mcp_server     # http://localhost:8100/mcp
claude mcp add --transport http aegisops http://localhost:8100/mcp --header "Authorization: Bearer $TOKEN"
```

## Measure it

```bash
uv run --env-file .env python -m evals.run_evals retrieval
uv run --env-file .env python -m evals.run_evals answers     # one model call per question
```

Each customer has fewer than a dozen text chunks, so recall@5 is always close to 1 and proves nothing. Use `--k 1`, look
at `mrr` and `missed`, and use the real embedding model: `uv sync --group embeddings`, then `AEGIS_EMBEDDER=fastembed`. Then add
documents and at least 30 questions of your own. Write down only numbers that you measured yourself.

## What this project does not show

The customers, documents and ERP are invented. It has no users and no uptime. In an interview, say so before you are
asked, and use Project 3 (`../projects/real-user-project.html`) to talk about real people.
