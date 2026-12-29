# Local Companion Practice Repo (Kotlin · Java · Python)

This repository pairs with the 32 interactive HTML lessons, 8 Timed Mock Interviews (`M01–M08`), and the **`LedgerFlow`** resume capstone.

## Quick Run Commands (Zero External Dependencies Required)

| Module | Stack | Run Command |
|---|---|---|
| `mocks/m01_android_feed/` | Kotlin Android Starter (planted bugs, no spoilers) | Open `FeedCacheBug.kt` in Android Studio / IntelliJ |
| `mocks/m02_android_sync/` | Kotlin Senior Sync Starter (planted bugs, no spoilers) | Open `SyncEngine.kt` in Android Studio / IntelliJ |
| `mocks/m03_springboot_booking/` | Java Service + Kotlin side snippet | `cd practice-repo/mocks/m03_springboot_booking && javac *.java && java BookingMockTest` |
| `mocks/m04_springboot_ledger/` | Java Idempotency & Conservation + Kotlin snippet | `cd practice-repo/mocks/m04_springboot_ledger && javac *.java && java LedgerMockTest` |
| `mocks/m05_python_logs/` | Python 3.9+ (`unittest` / `pytest`-compatible) | `python3 -m unittest discover -s practice-repo/mocks/m05_python_logs` |
| `ledgerflow/backend-java/` | Tenant-isolated Java double-entry ledger core | `cd practice-repo/ledgerflow/backend-java && javac *.java && java LedgerCoreTest` |
| `ledgerflow/evals/` | Python seeded property-based & IDOR eval harness | `python3 -m unittest discover -s practice-repo/ledgerflow/evals` |
| `ledgerflow/android-kotlin/` | Android Offline-First Room/Outbox/Tink contract | Open `LedgerAuditViewModel.kt` in Android Studio |

## Expected Initial State
- **Mock starters (`m01`–`m05`)** intentionally contain **planted AI-generated bugs** and exit with non-zero failure codes (`m03`–`m05`) until you diagnose and fix them!
- **`ledgerflow/backend-java/` & `ledgerflow/evals/`** pass 100% out of the box (500 seeded retry-storm fuzz operations + cross-tenant IDOR isolation + double-entry `∑delta == 0` checks).
