# Local Companion Practice Repo (Java · Kotlin · Python)

This folder pairs directly with the interactive HTML lessons, Mock AI Interviews (`M01–M06`), and the **`LedgerFlow`** capstone.

## Quick Run Commands (Verified Zero-Extra-Dependency)

| Module | Stack | Run Command |
|---|---|---|
| `mocks/m03_springboot_booking/` | Java (Spring-style service) + Kotlin snippet | `cd practice-repo/mocks/m03_springboot_booking && javac *.java && java BookingMockTest` |
| `mocks/m04_springboot_ledger/` | Java (idempotency & conservation) + Kotlin snippet | `cd practice-repo/mocks/m04_springboot_ledger && javac *.java && java LedgerMockTest` |
| `mocks/m05_python_logs/` | Python 3.9+ (`unittest` / `pytest`-compatible) | `python3 -m unittest discover -s practice-repo/mocks/m05_python_logs` |
| `ledgerflow/backend-java/` | Java double-entry ledger core + Kotlin snippets | `cd practice-repo/ledgerflow/backend-java && javac *.java && java LedgerCoreTest` |
| `ledgerflow/evals/` | Python property-based & AI-bug eval harness | `python3 -m unittest discover -s practice-repo/ledgerflow/evals` |
| `mocks/m01_android_feed/` & `m02_android_sync/` | Kotlin Android starter files | Open in Android Studio / IntelliJ (`kotlinc` not required to study/edit) |

## Expected Initial State
- **Mock starters (`m03`, `m04`, `m05`)** intentionally contain **planted AI-generated bugs** so you can diagnose, fix, and verify them locally just like a real interview!
- **`ledgerflow/backend-java/` & `ledgerflow/evals/`** start with a clean, **passing** core invariant baseline ready for you to extend into a full Spring Boot + Postgres + Android repository.
