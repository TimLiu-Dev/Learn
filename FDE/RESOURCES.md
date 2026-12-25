# Forward Deployed Engineer Resources

Checked in December 2026. Each lesson also names its own primary source.

## Knowledge

### The job
- [What are Forward Deployed Engineers, and why are they so in demand? (The Pragmatic Engineer)](https://newsletter.pragmaticengineer.com/p/forward-deployed-engineers)
  What the role is at different companies, and how to recognise a sales job with this title. Use for: lessons 0000, 0022, 0037.
- [Dev versus Delta (Palantir)](https://blog.palantir.com/dev-versus-delta-demystifying-engineering-roles-at-palantir-ad44c2a6e87)
  The original description, by the company that created the role. Use for: 0001.
- [Reflections on Palantir (Nabeel Qureshi)](https://nabeelqu.co/reflections-on-palantir)
  A former FDE about unclear problems and customers. One person's view. Use for: 0002, 0044.
- [FDE jobs data 2026 (Dexity)](https://dexity.com/intel/fde-jobs-data-2026) and [FDE salaries (Aced)](https://www.aced.io/jobs/fde/salary)
  Years, skills and pay from postings. Private websites with small samples from the United States. Use for: 0044, as a starting point for your own list.
- [The FDE interview guide (Aced)](https://www.aced.io/blog/forward-deployed-engineer-interview-the-definitive-2026-guide-fde)
  Rounds and their length. From a preparation company, so check with your recruiter. Use for: 0044.
- [User Interviews 101 (Nielsen Norman Group)](https://www.nngroup.com/articles/user-interviews/)
  How to ask without putting words into people's mouths. Use for: 0002, Project 3.

### Python, TypeScript, React
- [The Python Tutorial](https://docs.python.org/3/tutorial/) and [Pydantic](https://pydantic.dev/docs/validation/latest/get-started/)
  The language, and checking data from outside. Use for: 0040, `practice/p1_python`.
- [FastAPI Tutorial](https://fastapi.tiangolo.com/tutorial/) and [uv](https://docs.astral.sh/uv/)
  The web framework and the package tool of AegisOps. Use for: all milestones.
- [Thinking in React](https://react.dev/learn/thinking-in-react) and [You Might Not Need an Effect](https://react.dev/learn/you-might-not-need-an-effect)
  The model behind React, and its most common mistake. Use for: 0042, milestone M8.
- [TypeScript for Functional Programmers](https://www.typescriptlang.org/docs/handbook/typescript-in-5-minutes-func.html)
  The type system for people who already know one. Use for: 0042.

### Data and PostgreSQL
- [PostgreSQL: Window functions](https://www.postgresql.org/docs/current/tutorial-window.html), [INSERT ... ON CONFLICT](https://www.postgresql.org/docs/current/sql-insert.html#SQL-ON-CONFLICT), [CREATE INDEX](https://www.postgresql.org/docs/current/sql-createindex.html), [Row security](https://www.postgresql.org/docs/current/ddl-rowsecurity.html)
  The official manual. Use for: 0007, 0008, 0009, 0024, 0038.
- [Use The Index, Luke](https://use-the-index-luke.com/)
  How indexes work, explained for developers. Use for: 0009.
- [pgvector](https://github.com/pgvector/pgvector)
  Vectors in PostgreSQL. Version 1.0 from December 2026 changed defaults, so older articles can be wrong. Use for: 0015, 0026.
- [Stripe: Webhooks](https://docs.stripe.com/webhooks) and [Idempotent requests](https://docs.stripe.com/api/idempotent_requests)
  A good example of both sides of an integration. Use for: 0003, 0005.
- [Exponential Backoff And Jitter (AWS)](https://aws.amazon.com/blogs/architecture/exponential-backoff-and-jitter/)
  Why the random part matters, with measurements. Use for: 0006.
- [Splink guides (UK Ministry of Justice)](https://moj-analytical-services.github.io/splink/topic_guides/blocking/blocking_rules.html)
  Matching records at scale. Use for: 0023.

### Identity, networks, operation
- [OpenID Connect Core](https://openid.net/specs/openid-connect-core-1_0.html#IDTokenValidation) and [OpenFGA](https://openfga.dev/docs/fga)
  Checking a login token, and permissions from relations. Use for: 0011, 0025, 0026.
- [AWS: Subnets](https://docs.aws.amazon.com/vpc/latest/userguide/configure-subnets.html) and [IAM best practices](https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html)
  Use for: 0010, 0028.
- [Kubernetes: Debug running pods](https://kubernetes.io/docs/tasks/debug/debug-application/debug-running-pod/) and [Terraform](https://developer.hashicorp.com/terraform/docs)
  Use for: 0012, 0028, milestone E6.
- [OpenTelemetry primer](https://opentelemetry.io/docs/concepts/observability-primer/) and [GenAI conventions](https://github.com/open-telemetry/semantic-conventions-genai)
  The conventions can still change. Use for: 0029, milestone E5.
- [Site Reliability Engineering (Google, free)](https://sre.google/sre-book/table-of-contents/)
  Targets, error budgets, launches. Use for: 0036, 0039.

### AI applications
- [Claude API documentation](https://platform.claude.com/docs)
  Tool use, structured outputs, caching, prices. The course uses this API as its example. The ideas are the same elsewhere. Use for: 0016, 0017, 0041.
- [Building Effective Agents (Anthropic)](https://www.anthropic.com/research/building-effective-agents)
  When a fixed workflow is better than an agent. Use for: 0018.
- [Contextual Retrieval (Anthropic)](https://www.anthropic.com/research/contextual-retrieval)
  Word search, vectors and reranking, with measurements. Use for: 0014, 0015, 0020.
- [Docling](https://github.com/docling-project/docling)
  Reads PDF files with tables. Use for: 0013.
- [Your AI Product Needs Evals](https://hamel.dev/blog/posts/evals/), [Evals FAQ](https://hamel.dev/blog/posts/evals-faq/) and [LLM as a judge](https://hamel.dev/blog/posts/llm-judge/) (Hamel Husain)
  From reading failures to automatic tests. Use for: 0019, 0021, 0034.
- [Model Context Protocol, version 2026-07-28](https://modelcontextprotocol.io/docs/2026-07-28/learn/architecture)
  Articles from before July 2026 describe an older protocol with sessions. Use for: 0032, milestone E3.
- [OWASP Top 10 for LLM Applications](https://genai.owasp.org/llm-top-10/)
  What attackers try. Use for: 0027, 0031, 0035.
- [vLLM](https://docs.vllm.ai/)
  Running a model on your own servers. Only when a job needs it. Use for: 0030.
- [Best practices for Claude Code](https://code.claude.com/docs/en/best-practices)
  Working with a coding agent. Use for: 0043.

## Wisdom (Communities)

- [FDE Community](https://fde.community/)
  People who do this work. Use for: practice interviews, and questions about real projects.
- [r/FDEngineering](https://www.reddit.com/r/FDEngineering/)
  Open discussion of jobs and interviews. Quality varies. Use for: checking what a posting really means.
- Your own company's support, implementation or sales engineers
  The nearest people who talk with customers every day. Use for: listening to a real customer call.

## Gaps

- There is no good public source with real scoring sheets for the decomposition round. Replace it with practice with a person.
- Salaries and requirements outside the United States. Collect postings in your own region.
