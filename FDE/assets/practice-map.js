// Real work for each lesson, outside the browser. course-shell.js shows it above the lesson footer.
// Shape: { where, time, steps: [html], done: "text of the checkbox" }. A lesson without an entry has no extra task.
(function () {
  const aegis = (test) => `<code>uv run pytest tests/${test}</code>`;
  window.FDEPractice = {
    "0000": {
      where: "On your computer", time: "1 h",
      steps: [
        "Install Git, Node (version 22 or 24), an editor such as <a href=\"https://code.visualstudio.com/docs/python/python-tutorial\" target=\"_blank\" rel=\"noopener\">VS Code with its Python extension</a>, and <a href=\"https://docs.astral.sh/uv/getting-started/installation/\" target=\"_blank\" rel=\"noopener\"><code>uv</code></a>. Docker can wait until lesson 0012.",
        "Collect 10 real job postings with the words \"forward deployed\", \"solutions engineer\" or \"implementation engineer\". Save the text, because postings disappear.",
        "Count which skills, years and travel they ask for. Compare this with the Master Plan."
      ],
      done: "I have the tools, and 10 postings saved with my notes."
    },
    "0040": {
      where: "practice/p1_python", time: "90 min",
      steps: ["In <code>practice/</code> run <code>uv sync</code>, then <code>uv run pytest p1_python</code>. All tests fail.", "Open the folder <code>practice/</code> in your editor. In VS Code run \"Python: Select Interpreter\" and choose <code>.venv</code>.", "Write the six functions. Run the tests after each one."],
      done: "All tests in p1_python pass, and I wrote the code myself."
    },
    "0001": {
      where: "aegisops, first look", time: "40 min",
      steps: ["Read <code>aegisops/README.md</code> and both files in <code>configs/tenants/</code>.", "Copy <code>aegisops/</code> into its own Git repository and make the first commit. You work there from now on.", "Read <code>services/ingest/triage.py</code>. Do not solve it yet. Write down three odd records that it must survive."],
      done: "The project is in its own repository, and I have three odd records on paper."
    },
    "0002": {
      where: "With a real person", time: "1 h",
      steps: ["Ask somebody who repeats a boring task at work, in a club or in the family. Use the five interview steps for 20 minutes.", "Write one page: who, what happens today, how often, what it costs, the smallest useful help.", "Read it to them. Correct what you misunderstood. Keep the page: this can become Project 3."],
      done: "Somebody confirmed that my one page describes their problem correctly."
    },
    "0003": {
      where: "On paper", time: "20 min",
      steps: ["Take one screen of an app that you know. Draw what happens on the server from the tap to the answer.", "Mark where the company of the user is checked, and what happens when the same request arrives twice."],
      done: "I drew one request, with the tenant check and the repeated request."
    },
    "0059": {
      where: "aegisops, reading services/api.py and tests/test_api.py", time: "45 min",
      steps: [
        "Open <code>aegisops/services/api.py</code> and <code>aegisops/tests/test_api.py</code>. Trace how <code>Depends</code> injects the authenticated caller and tenant into routes.",
        "List every route in <code>services/api.py</code>, note whether it uses <code>def</code> or <code>async def</code>, and check whether any blocking I/O sits inside an <code>async def</code>.",
        "In <code>practice/</code>, write a 25-line FastAPI + Pydantic v2 micro-script with one validated POST route and two <code>TestClient</code> tests (one 200, one 422) and run it with <code>uv run pytest</code>."
      ],
      done: "I traced Depends in aegisops/services/api.py and ran a passing TestClient test."
    },
    "0004": {
      where: "practice/p5_timed", time: "2 times 30 min",
      steps: ["Solve <code>sessions</code> and then <code>rollout_plan</code> with a timer and without AI help. Speak aloud.", "Test: <code>uv run pytest p5_timed -k \"test_1 or test_2\"</code>.", "Leave <code>reconcile</code> for lesson 0044."],
      done: "I solved two problems against the clock, and I know what cost me the most time."
    },
    "0005": {
      where: "aegisops, milestone M1", time: "2 to 3 h",
      steps: ["Write <code>hmac_guard.py</code> and <code>triage.py</code>.", `Test: ${aegis("test_m1_ingest.py")}`, "Commit."],
      done: "M1 is green and committed."
    },
    "0006": {
      where: "aegisops, first half of M3", time: "90 min",
      steps: ["Read <code>devtools/mock_erp.py</code>. Which bad habits does it have?", "Write <code>get_with_retry</code> and <code>fetch_changed_orders</code> in <code>erp_client.py</code>.", "Test: <code>uv run pytest tests/test_m3_sync.py -k \"waits or backoff or gives_up or mistakes\"</code>"],
      done: "The four retry tests pass."
    },
    "0007": {
      where: "aegisops, milestones M2 and M3", time: "3 to 4 h",
      steps: ["Write <code>store.py</code> (M2). Then write <code>sync_orders</code> (the rest of M3).", `Test: ${aegis("test_m2_store.py tests/test_m3_sync.py")}`, "Remove the <code>WHERE</code> from your upsert once and look at which tests fail. Put it back and commit."],
      done: "M2 and M3 are green, and I saw which test protects against old updates."
    },
    "0008": {
      where: "practice/p2_sql, queries 1 to 5", time: "1 h",
      steps: ["Read <code>data.sql</code> first. Then write the result you expect on paper before you write each query.", "Test: <code>uv run pytest p2_sql</code>"],
      done: "Queries 1 to 5 are right."
    },
    "0009": {
      where: "practice/p2_sql and aegisops", time: "2 h",
      steps: ["Write queries 6 to 8.", "Write the cursor and list functions in <code>services/orders.py</code> (first half of M4).", "Test: <code>uv run pytest tests/test_m4_auth_orders.py -k \"cursor or pages or orders_ or limits\"</code>"],
      done: "All eight queries and the order list are right."
    },
    "0010": {
      where: "On paper and in the terminal", time: "30 min",
      steps: ["Run <code>curl -v https://example.com</code>. Find the DNS name, the IP address, the TLS version and who issued the certificate.", "Draw AegisOps inside a customer's network: which part is private, which connection goes out, and who may open it?"],
      done: "I can explain my drawing without notes."
    },
    "0011": {
      where: "aegisops, milestone M4", time: "3 h",
      steps: ["Write <code>verify_token</code> and <code>load_principals</code> in <code>services/auth.py</code>.", `Test: ${aegis("test_m4_auth_orders.py")}`, "Now write a route without help: <code>GET /v1/orders/{order_id}</code> in <code>services/api.py</code>. Another tenant's order gives 404, the same as an order that does not exist. Write three tests for it, with <code>tests/test_api.py</code> as the example. Then show me both.", "Commit."],
      done: "M4 is green, and my own route has three tests."
    },
    "0012": {
      where: "Docker and aegisops", time: "2 h",
      steps: ["Install Docker. Start the database and the API as described under \"Run it\" in the README.", "<code>seed</code> saves only the people for now. The documents need milestone M5.", "Send one webhook and look at the row with <code>docker compose exec db psql -U aegisops</code>.", "Stop the database. Compare <code>/healthz</code> and <code>/readyz</code>.", "Push the repository to GitHub and look at the first CI run. Red tests for later milestones are normal."],
      done: "I saw my own order in the database, and I can explain both health addresses."
    },
    "0041": {
      where: "practice/p3_tool_loop", time: "2 h",
      steps: ["Write <code>run_tool</code> and <code>run_agent</code>. Test: <code>uv run pytest p3_tool_loop</code>.", "Set a spending limit in the console of your model provider. Then run <code>live.py</code> with a real model.", "Print <code>response.usage</code> for each turn. Calculate what 1,000 such questions would cost."],
      done: "My loop works with a real model, and I know the price of one question."
    },
    "0013": {
      where: "With three PDF files", time: "1 h",
      steps: ["Take a text PDF, a scanned page and one with a table. Use files without private data.", "Copy the text out of each one by hand. What is lost?", "Decide for each one: normal text extraction, OCR or a vision model? Give the reason in one sentence."],
      done: "I have a decision and a reason for three real files."
    },
    "0014": {
      where: "aegisops, first half of M5", time: "90 min",
      steps: ["Write <code>chunk_markdown</code>.", "Test: <code>uv run pytest tests/test_m5_retrieval.py -k \"sections or blocks\"</code>", "Add one Markdown document of your own to <code>data/docs/</code> and look at its chunks."],
      done: "The chunk tests pass, and the chunks of my own document make sense alone."
    },
    "0015": {
      where: "aegisops, rest of M5", time: "3 h",
      steps: ["Write <code>index_document</code> and <code>hybrid_search</code>. Start with one search, then add the second one.", `Test: ${aegis("test_m5_retrieval.py")}`, "Commit."],
      done: "M5 is green and committed."
    },
    "0016": {
      where: "aegisops, first half of M6", time: "90 min",
      steps: ["Write <code>complete</code> and <code>citation_problem</code> in <code>answer.py</code>.", "Test: <code>uv run pytest tests/test_m6_answer.py -k \"citation_rules or structured or unusable\"</code>"],
      done: "The model call and the citation check are green."
    },
    "0017": {
      where: "aegisops, rest of M6", time: "2 h",
      steps: ["Write <code>answer_question</code>.", `Test: ${aegis("test_m6_answer.py tests/test_api.py")}`, "Run <code>seed</code> again. Now it loads the documents too.", "Ask your API a real question with the <code>curl -N</code> command from the README and watch the events arrive."],
      done: "M6 is green, and I got a real answer with a source."
    },
    "0042": {
      where: "aegisops, milestone M8", time: "3 h",
      steps: ["In <code>apps/workbench</code> write <code>chat.ts</code> and <code>sse.ts</code>. Test: <code>npm install</code>, then <code>npm test</code>.", "Run <code>npm run dev</code>, sign in with a development token and ask a question.", "Write your own <code>docs/runbook.md</code>."],
      done: "M8 is green, and I used my own screen."
    },
    "0018": {
      where: "On paper", time: "20 min",
      steps: ["Take three AI features that you know. For each one: fixed workflow or free agent?", "For each agent, name the worst thing it can do in one step, and who would notice."],
      done: "I have three decisions with a reason."
    },
    "0031": {
      where: "practice/p3_tool_loop", time: "45 min",
      steps: ["Add a tool <code>cancel_order</code> to <code>live.py</code>. It must ask you in the terminal before it does anything, and show the exact arguments.", "Say no, and look at what the model tells the user."],
      done: "My agent accepts a no, and does not claim that the order was cancelled."
    },
    "0032": {
      where: "practice/p4_mcp", time: "90 min",
      steps: ["Write <code>build_server</code>. Test: <code>uv run pytest p4_mcp</code>.", "Connect it to an AI client that you use. The command is at the top of <code>server.py</code>.", "Ask for something that is out of stock. Improve your tool text until the model reacts well."],
      done: "A real AI client uses my server."
    },
    "0019": {
      where: "aegisops, milestone M7", time: "half a day",
      steps: ["Write <code>recall_at_k</code>, <code>reciprocal_rank</code> and <code>evaluate_retrieval</code>.", `Test: ${aegis("test_m7_evals.py")}`, "Add documents and questions of your own, until you have at least 30 questions.", "Run <code>evals.run_evals answers</code>. Read all answers and mark each one."],
      done: "M7 is green, and I marked at least 30 answers by hand."
    },
    "0043": {
      where: "Your own repository", time: "1 h",
      steps: ["Give a coding agent a boring task in AegisOps, for example more demo data. Use the four parts of a good task.", "Read the whole diff. Write down everything that you had to correct.", "Do not use it for the milestones."],
      done: "I reviewed an agent's change and found at least one thing to question."
    },
    "0020": {
      where: "aegisops, all of Core", time: "1 to 2 weeks",
      steps: ["All tests from <code>test_m1</code> to <code>test_m7</code> and <code>test_api</code> are green.", "Do the five experiments of section 2, and write down what surprised you.", "Write your first ADR (architecture decision record: the situation, the decision and its price, on one page) with the template in <code>docs/adr/</code>."],
      done: "The whole path works, and I have written down at least two surprises."
    },
    "0021": {
      where: "aegisops, all of Core", time: "about 1 week",
      steps: ["Fill in the table of numbers.", "Deploy it, or record it. Write the first screen of the README.", "Record the two-minute demo, watch it, and record it again."],
      done: "Somebody else watched my demo and could say what the system does."
    },
    "0044": {
      where: "With other people", time: "2 weeks, a little each day",
      steps: ["Solve <code>reconcile</code> in <code>practice/p5_timed</code> with a timer.", "Do two practice decomposition rounds: one with me in the chat, one with a person.", "Write your four stories, and tell them aloud without notes.", "Apply for 5 jobs that fit. Write down each question that you could not answer well."],
      done: "I sent 5 applications and did 2 practice rounds."
    },
    "0022": {
      where: "Your Project 3", time: "45 min",
      steps: ["Find one part that a second user would need in a different way.", "Decide: setting, small adapter, or not at all? Write four sentences about it."],
      done: "I wrote down one decision, and what would change it."
    },
    "0023": {
      where: "practice, a new file", time: "90 min",
      steps: ["Write 20 invented company records with typing errors, old names and one shared email address.", "Write a function that groups them. Count false matches and missed matches separately."],
      done: "I know both error counts of my matching."
    },
    "0024": {
      where: "aegisops, milestone E2", time: "3 h",
      steps: ["Do the E1 part of <code>db/migrations/002_enterprise.sql</code> first (row-level security), and then the E2 part.", "Write <code>text2sql_guard.py</code>.", `Test: ${aegis("test_e2_sql_guard.py")}`, "Write three attacks of your own as new test cases."],
      done: "E2 is green, with three attacks of my own."
    },
    "0025": {
      where: "aegisops", time: "30 min",
      steps: ["Set <code>active</code> to false for <code>ana</code> while she is signed in. When does her access end, and why?", "Find out in <code>services/auth.py</code> what would happen if only the token were checked."],
      done: "I can explain when access ends, and which line causes it."
    },
    "0026": {
      where: "aegisops, milestone E1", time: "2 h",
      steps: ["Add the permission filter inside both searches.", `Test: ${aegis("test_e1_isolation.py")}`, "Move the filter behind the <code>LIMIT</code> once. Which test notices it?"],
      done: "E1 is green, and I saw the test that catches the late filter."
    },
    "0027": {
      where: "aegisops", time: "45 min",
      steps: ["Search your logs and traces for a real email address after ten test requests.", "List every place where a customer's text is stored, and who can read it there."],
      done: "I have a list of all places with customer text."
    },
    "0028": {
      where: "aegisops, milestone E6", time: "2 h",
      steps: ["Complete both files in <code>infra/k8s/</code>.", `Test: ${aegis("test_e6_infra.py")}`, "Optional: install Terraform and run <code>terraform init -backend=false</code> and <code>terraform validate</code>. Do not run <code>apply</code>."],
      done: "E6 is green, and I can explain each open port."
    },
    "0029": {
      where: "aegisops, milestone E5", time: "90 min",
      steps: ["Write <code>traced_model_call</code> and use it in <code>answer.py</code>.", `Test: ${aegis("test_e5_telemetry.py")}`, "Set <code>AEGIS_TRACE=console</code> and look at a real span."],
      done: "E5 is green, and my spans contain no customer text."
    },
    "0030": {
      where: "Spreadsheet / optional (when a job needs self-hosting)", time: "30 min",
      steps: ["Pick one real workload volume (requests/month, input/output tokens, peak RPS) and compute break-even between an enterprise cloud gateway (Bedrock/Vertex) and self-hosted <code>vLLM</code>.", "Write three bullet points listing the non-GPU engineering costs (patching, model swaps, on-call) so your estimate stays honest."],
      done: "I computed break-even including engineering overhead, not just GPU hourly rent."
    },
    "0033": {
      where: "On paper / optional (when a job needs multi-step durable agents)", time: "30 min",
      steps: ["Draw a 4-step workflow that pauses for human approval after step 2 and may crash after step 3.", "Mark what is stored in each checkpoint and which side effect needs an idempotency key on replay."],
      done: "I drew a checkpointed workflow and marked every replay-safe boundary."
    },
    "0034": {
      where: "aegisops, first half of E4", time: "2 h",
      steps: ["Write <code>cohens_kappa</code>. Test: <code>uv run pytest tests/test_e4_judge_redteam.py -k kappa</code>.", "Mark at least 20 answers by hand first, then run <code>evals.run_evals judge</code>.", "Read every case in which you and the model disagree. Who was right?"],
      done: "I know how far the judge agrees with me, and why it does not."
    },
    "0035": {
      where: "aegisops, rest of E4", time: "2 h",
      steps: ["Write <code>attack_succeeded</code>.", `Test: ${aegis("test_e4_judge_redteam.py")}`, "Add five attacks of your own, and run <code>evals.run_evals redteam</code> with a real model."],
      done: "E4 is green, with five attacks of my own."
    },
    "0036": {
      where: "With another person", time: "1 h",
      steps: ["Give a friend your runbook and an invented problem. Watch and say nothing.", "Write down each place where they stopped. Repair the runbook."],
      done: "Somebody solved a problem with my runbook."
    },
    "0037": {
      where: "With another person", time: "2 h",
      steps: ["Do one complete system design round about something you really operate.", "Ask for the two weakest moments, and repeat only those."],
      done: "I did one full round and repeated the weak parts."
    },
    "0038": {
      where: "aegisops, milestone E3", time: "2 to 3 weeks",
      steps: ["Write <code>approvals.py</code> and <code>mcp_server.py</code>.", `Test: ${aegis("test_e3_approvals.py")}`, "Connect a real AI client with the commands in the README. Ask it for a refund, and approve it as <code>bo</code>."],
      done: "E3 is green, and a refund went from the AI client to the approver."
    },
    "0039": {
      where: "aegisops, all of Enterprise", time: "about 2 weeks",
      steps: ["All tests are green: <code>uv run pytest</code>.", "Write two more ADRs, with a real price for each decision.", "Hand the system over to a person with the five points of section 3."],
      done: "Somebody else started and repaired the system without my help."
    },
    "0045": {
      where: "Docker PostgreSQL (started in lesson 0012)", time: "90 min",
      steps: ["With your AegisOps Docker Postgres running from lesson 0012, open two <code>docker compose exec db psql -U aegisops</code> terminals and reproduce a row-lock deadlock by locking two orders in opposite order.", "Fix the order so both transactions lock ascending IDs and confirm no deadlock happens.", "Write down a 4-step expand-and-contract plan to rename one column in <code>orders</code> with <code>SET lock_timeout = '3s'</code>."],
      done: "I reproduced and prevented a deadlock, and wrote an expand-and-contract plan."
    },
    "0046": {
      where: "On paper or Docker Redis", time: "1 h",
      steps: ["Sketch where a tenant-prefixed Redis cache sits in front of <code>GET /v1/orders</code>, with TTL + jitter.", "Draw the retry and DLQ path for a 90-second PDF parsing job using SQS (visibility timeout) vs Kafka (consumer group offset)."],
      done: "I sketched both the cache-aside flow and the queue/DLQ flow."
    },
    "0047": {
      where: "Spreadsheet / docs", time: "1 h",
      steps: ["Pick 5 realistic SOC 2 / GDPR questions for AegisOps and answer each with <em>Yes (with evidence)</em>, <em>No (with gap)</em>, or <em>Customer-managed</em>.", "Build a 1-page ROI/TCO sheet with conservative 50% adoption, LLM + cloud + ops maintenance cost, and payback months."],
      done: "I have 5 evidence-backed security answers and a conservative ROI/TCO sheet."
    },
    "0048": {
      where: "PostgreSQL / local API", time: "1 h",
      steps: ["Enable or inspect <code>pg_stat_statements</code> on a local Postgres database and rank the top 5 queries by <code>total_exec_time</code>.", "Draft a 1-page blameless postmortem for one bug you hit during AegisOps with an owner, due date, and verification check."],
      done: "I ranked queries by total execution time and drafted one blameless postmortem."
    },
    "0049": {
      where: "Your Spring Boot project", time: "1 h",
      steps: ["Replace one mutable DTO with a Java 25 <code>record</code> (or Kotlin <code>data class</code>) and model one error outcome with a <code>sealed interface</code>.", "Check your container's <code>-XX:MaxRAMPercentage</code> and confirm non-heap headroom."],
      done: "I refactored one DTO + result union and verified JVM container memory headroom."
    },
    "0050": {
      where: "Your Spring Boot project", time: "2 h",
      steps: ["Add Bean Validation (<code>@Valid</code>) and a <code>@RestControllerAdvice</code> returning RFC 9457 <code>ProblemDetail</code>.", "Configure a stateless OAuth2/JWT <code>SecurityFilterChain</code> with exact CORS origins and a dual-key rotation note."],
      done: "My Spring Boot API fails closed, validates DTOs, and returns ProblemDetail errors."
    },
    "0051": {
      where: "Your Spring Boot project", time: "2 h",
      steps: ["Enable Hibernate SQL logging on one list endpoint, fix any N+1 query with <code>JOIN FETCH</code> or <code>@EntityGraph</code>, and assert query count.", "Add one Flyway migration and one JUnit 6 + Testcontainers Postgres integration test with <code>ddl-auto=validate</code>."],
      done: "I eliminated an N+1 query and ran a passing Testcontainers Postgres test."
    },
    "0052": {
      where: "Architecture ADR + repo", time: "90 min",
      steps: ["Write a 1-page ADR splitting one feature between Spring Boot 4.1 (auth, audit, billing, rate limits) and private FastAPI (hybrid RAG, MCP, evals).", "Verify W3C <code>traceparent</code> propagation between the two services."],
      done: "I wrote the hybrid gateway ADR and verified the internal trust boundary."
    },
    "0053": {
      where: "Capstone repo", time: "ongoing",
      steps: ["Choose one Path A capstone: (1) Hybrid Spring Boot 4.1 + FastAPI AI Gateway, or (2) Open-Weight vs Frontier Eval & Cost Benchmark Harness.", "Write week-1 acceptance criteria (including accuracy, P95 latency, and USD cost per 1,000 tasks for Capstone 2)."],
      done: "I scoped my Path A capstone with measurable acceptance tests."
    },
    "0054": {
      where: "Android Studio", time: "1 h",
      steps: ["Check whether your test phone supports ML Kit GenAI / AICore (Gemini Nano).", "Add a serialized single-worker coroutine dispatcher and an <code>onTrimMemory</code> unload hook to a small Android sample."],
      done: "I checked AICore availability and wired serialized inference + onTrimMemory."
    },
    "0055": {
      where: "Android Studio / CLI", time: "90 min",
      steps: ["Run one tiny quantized model locally using LiteRT-LM (or <code>llama.cpp</code> on your laptop as a baseline).", "Implement a runtime capability check: NPU → GPU → CPU (XNNPACK) → cloud fallback."],
      done: "I ran one quantized model locally and verified the fallback chain."
    },
    "0056": {
      where: "Python + device", time: "90 min",
      steps: ["Calculate total RAM (weights + KV cache + overhead) for one 1B–3B model at 2K vs 8K context on your target phone.", "Inspect one runtime profiler trace to confirm whether any ops fall back from NPU/GPU to CPU."],
      done: "I computed KV-cache RAM at two context lengths and checked op fallback counts."
    },
    "0057": {
      where: "Real Android phone", time: "90 min",
      steps: ["Run a 15-minute sustained loop on a real phone (unplugged, fixed prompts) logging TTFT, tok/s, peak PSS (<code>dumpsys meminfo</code>), and <code>getThermalHeadroom()</code>.", "Record chipset, RAM, OS version, runtime version, and quant format in a Markdown table."],
      done: "I logged a reproducible 15-minute thermal and memory benchmark on real hardware."
    },
    "0058": {
      where: "Capstone repo", time: "ongoing",
      steps: ["Build the Path C-over-A Hybrid App/SDK: Kotlin Android (LiteRT-LM or Gemini Nano) + FastAPI cloud fallback + deterministic privacy/offline/thermal/cost router.", "Verify SHA-256 + smoke-test rollback on model swap and measure % cloud cost reduction vs cloud-only."],
      done: "My hybrid router enforces privacy fail-closed rules and measures cloud cost reduction."
    }
  };
})();
