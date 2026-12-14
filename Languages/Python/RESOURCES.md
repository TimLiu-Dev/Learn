# Python & AI Backend Engineering (2027) Resources

## Knowledge (Primary Specifications & Documentation)

- [Official Python 3 Documentation (3.12–3.15 Library, Language Reference, Data Model)](https://docs.python.org/3/)
  Authoritative primary specification for Python syntax, built-in types, `decimal`, `asyncio`, `sqlite3`, and data model dunders. Also see [What's New in Python 3.14](https://docs.python.org/3/whatsnew/3.14.html) (PEP 649 deferred annotations, PEP 750 `t"..."` template strings, PEP 779 official free-threading, PEP 734 `concurrent.interpreters`) and Python 3.15 (`abi3t` stable free-threaded ABI, PEP 686 UTF-8 default, PEP 814 `frozendict`, PEP 810 lazy imports).
- [Ned Batchelder: "Facts and Myths about Python Names and Values"](https://nedbatchelder.com/text/names1.html)
  The clearest mental-model talk/article on Python variables as name bindings, aliasing, mutability, and function argument passing. Use for: Lesson 01 and Phase 1–2 memory reasoning.
- [roadmap.sh — Python Developer Roadmap](https://roadmap.sh/python)
  Industry baseline topic map across core Python, DSA, packaging, typing, testing, concurrency, and web frameworks.
- [Astral Toolchain Documentation (`uv`, `ruff`, `ty`)](https://docs.astral.sh/)
  Primary reference for 2027 Python dependency management, PEP 723 inline script metadata, monorepo workspaces (`uv`), ultra-fast linting/formatting (`ruff`), and Rust-powered static type checking/LSP (`ty`). Use for: Lessons 09, 10, 12, 19, and Capstone 21.
- [Pydantic v2](https://docs.pydantic.dev/latest/) & [PydanticAI Documentation](https://ai.pydantic.dev/)
  Canonical guides to runtime boundary validation, `pydantic-settings`, typed agent tool-calling loops, automatic validation retries, and structured evaluation harnesses. Use for: Lessons 10, 16, 20, and Capstone 21.
- [Model Context Protocol (MCP) Official Specification](https://modelcontextprotocol.io/)
  The 2027 open standard for decoupling AI agents from backend tools, resources, and prompts over JSON-RPC 2.0. Use for: Lesson 20 and Capstone 21.
- [FastAPI Official Documentation](https://fastapi.tiangolo.com/)
  Primary reference for ASGI web APIs, dependency injection, lifespan pools, OpenAPI 3.1 contracts, and streaming `StreamingResponse` / SSE endpoints. Use for: Lesson 16 and Capstone 21.
- [SQLAlchemy 2.0 Documentation](https://docs.sqlalchemy.org/en/20/) & [pgvector-python](https://github.com/pgvector/pgvector-python)
  Authoritative guides to typed async ORM models, transaction boundaries, row locking, and HNSW vector + hybrid RRF search in PostgreSQL. Use for: Lesson 17 and Capstone 21.
- [OpenTelemetry Python & GenAI Semantic Conventions](https://opentelemetry.io/docs/specs/semconv/gen-ai/)
  Standard specification for distributed traces, `gen_ai.*` token/cost/latency attributes, and vendor-neutral AI backend observability. Use for: Lesson 19, Lesson 20, and Capstone 21.
- [Python Free-Threading Guide (`py-free-threading.github.io`)](https://py-free-threading.github.io/)
  Canonical compatibility tracker and engineering guide for running multi-core Python without the GIL (`python3.14t` / `3.15t`). Use for: Lessons 13 and 14.
- [Book: _Fluent Python_ (2nd ed.) — Luciano Ramalho](https://www.oreilly.com/library/view/fluent-python-2nd/9781492056348/)
  Deep dive into Python's data model, iterators, decorators, protocols, and concurrency. Use for: Phase 2 and Phase 4 senior-level depth.

## Wisdom (Practitioner Communities)

- [Python Discourse (`discuss.python.org`)](https://discuss.python.org/)
  Official core Python community forum (PEPs, packaging, typing, free-threading).
- [PyCon US & AI Engineer Video Archives (`pyvideo.org`)](https://pyvideo.org/)
  High-signal engineering talks by core developers and production AI systems architects.
- [r/Python](https://www.reddit.com/r/Python/) & [PySlackers](https://pyslackers.com/)
  Practitioner communities for code review, architecture feedback, and sharing your DocuPulse AI Capstone repository.
