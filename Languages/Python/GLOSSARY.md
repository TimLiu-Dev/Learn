# Python & AI Backend Engineering Glossary (2027)

Canonical terminology across all 21 modules. Use these exact terms when reading lessons, answering quizzes, or explaining system design in interviews.

## Phase 1 · Core Mental Models (Lessons 01–05)
- **Name Binding:** Connecting a variable name (label) to a heap-allocated `PyObject`. Assignment (`b = a`) copies the reference, never the underlying object.
- **Aliasing:** When two or more names point to the exact same object in memory (`id(a) == id(b)`). Mutating through one alias is visible through all others.
- **Object Identity (`is`) vs. Value Equality (`==`):** `is` checks if two references point to the exact same memory address; `==` calls `__eq__()` to compare contents. Reserve `is` for singletons like `None`.
- **Truthiness & Short-Circuiting:** Python treats empty containers (`""`, `[]`, `{}`), `0`, `0.0`, `None`, and `False` as falsy; everything else is truthy (including `"false"`!). `a or b` returns the deciding operand without coercing to `bool`.
- **Template String / t-String (`t"..."`, PEP 750):** Python 3.14+ literal returning a `Template` object that keeps static text separate from interpolated values so SQL, HTML, and AI prompt processors can sanitize inputs safely.
- **Guard Clause:** Checking invalid inputs at the very top of a function and returning/raising early so the main happy path stays flat at one indentation level.
- **Hashable:** An object with a stable `__hash__()` across its lifetime and a matching `__eq__()`, usable as a `dict` key or `set` element (`str`, `int`, `tuple` of immutables, frozen `@dataclass`).
- **LEGB Rule:** Python's four-tier name lookup order: **L**ocal &rarr; **E**nclosing closure &rarr; **G**lobal (module) &rarr; **B**uilt-in.
- **Context Manager (`with`):** An object implementing `__enter__` and `__exit__` (or `@contextmanager` with `try/finally`) guaranteeing deterministic resource cleanup even when exceptions occur.

## Phase 2 · OOP, Data Model & Packaging (Lessons 06–09)
- **Dunder (Special) Methods:** Double-underscore hooks (`__repr__`, `__eq__`, `__iter__`, `__enter__`) that integrate custom classes into Python's built-in syntax and operators.
- **Structural Subtyping (`typing.Protocol`):** Static duck typing—any class implementing the required method signatures satisfies a `Protocol` without inheriting from it.
- **Iterable vs. Iterator:** An *Iterable* implements `__iter__()` to produce a fresh cursor; an *Iterator* implements `__next__()` (and `__iter__` returning `self`) and exhausts permanently after one pass.
- **Generator (`yield`):** A function that pauses execution and yields items lazily one at a time in `O(1)` memory instead of materializing a full list in RAM.
- **Decorator & Descriptor:** A *decorator* wraps a function/class at definition time (always pair with `@functools.wraps`); a *descriptor* (`__get__`/`__set__`) intercepts attribute lookup (powering `@property`, methods, and ORM fields).
- **`src/` Layout & `uv` Lockfile:** Placing package code under `src/<pkg>/` so tests import the installed distribution, paired with `uv.lock` (`uv sync --frozen`) for byte-for-byte reproducible environments.

## Phase 3 · Typing, DSA & Quality Engineering (Lessons 10–12)
- **Static Typing vs. Runtime Validation:** Static checkers (`ty`, `pyright`, `mypy`) verify type annotations before code runs; `Pydantic v2` validates and parses untrusted JSON/env payloads at runtime system boundaries.
- **Deferred Annotations (PEP 649):** Python 3.14+ behavior where type hints are evaluated lazily only when inspected, eliminating most circular forward-reference errors at import time.
- **Dependency Fake vs. Mock:** A *Fake* is a fast in-memory implementation of a `Protocol` (e.g., `FakeLLMClient`) used for deterministic behavioral tests; a *Mock* records calls to verify side-effect interactions.

## Phase 4 · Memory, Concurrency & Asyncio (Lessons 13–15)
- **Reference Counting & Cyclic GC:** CPython frees objects immediately when `ob_refcnt` hits `0`, backed by a generational garbage collector (`gc`) and `weakref` to reclaim or avoid reference cycles.
- **GIL & Free-Threaded Python (PEP 779 / `abi3t`):** The Global Interpreter Lock serializes Python bytecode per process in classic builds; Python 3.14+ officially supports free-threaded builds (`python3.14t`/`3.15t`) for true multi-core threads.
- **Structured Concurrency (`asyncio.TaskGroup`):** Scoping concurrent tasks to an `async with` block that automatically cancels sibling tasks on error and awaits all children before exiting.
- **Backpressure:** Bounding concurrency (`asyncio.Semaphore`) and queue depth (`asyncio.Queue(maxsize=N)`) so fast producers pause instead of exhausting RAM or triggering upstream HTTP `429` storms.

## Phases 5–6 · Production AI Backends & Capstone (Lessons 16–21)
- **ASGI & Server-Sent Events (SSE):** Asynchronous Server Gateway Interface (`async def app(scope, receive, send)`) powering FastAPI, paired with `text/event-stream` frames (`\n\n`-delimited) for real-time LLM token streaming.
- **Reciprocal Rank Fusion (RRF):** Combining keyword (BM25/FTS) and vector (`pgvector` HNSW) rankings via $\sum \frac{1}{k + \text{rank}}$ so exact identifiers and semantic paraphrases both surface reliably without fragile score calibration.
- **Idempotency Key & Token Bucket:** Deduplicating retried writes via `(tenant_id, content_hash)` / `Idempotency-Key` headers, and capping burst + sustained request/token rates per tenant.
- **Model Context Protocol (MCP):** The open JSON-RPC 2.0 client-server protocol (`tools/list`, `tools/call`, resources, prompts) decoupling AI agents from backend tool integrations.
- **Typed Agent Validation Retry Loop:** Enforcing a Pydantic schema on model/tool outputs and automatically feeding `ValidationError` feedback back to the LLM within a bounded step budget (`PydanticAI` pattern).
- **Golden-Dataset & Trajectory Evals:** Automated CI quality gates measuring retrieval `Recall@K`, schema pass rate, citation grounding, and multi-step agent tool-call accuracy before deployment.
