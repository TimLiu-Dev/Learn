# PrepPulse — Adaptive Technical & Quant Assessment Simulator

PrepPulse is an offline-capable, zero-dependency assessment simulator and core testing engine built to train for **2027 Software Engineering quantitative, logical, and technical screens** (Epic Systems 4-part SWE assessment, CCAT, SHL numerical reasoning, and optional Quant speed drills).

## Features

- **6 Assessment Modes:** Epic Part 1 Speed Sprint (procedural), Epic Part 2 Exact-Entry Word & Logic Problems (8 archetypes), Epic Part 3 MINI-MIIS Spec Trace (procedural), CCAT Rapid Context-Switching (series + verbal + backtracking constraint solver, 18s pace), 2027 SHL Verify Interactive & Financial Tables (forward-only), and Quant Speed Sprint (`+1 / -1` negative marking).
- **Deterministic Seeded Replay:** Every procedural drill uses an FNV-1a + Mulberry32 seeded PRNG (`src/rng.js`) so any session can be replayed identically from its seed.
- **Exact-Entry Grader:** Parses integers, decimals, mixed fractions (`1 1/2`), currency (`$1,200`), and percents (`37.5%`) with IEEE-754 epsilon tolerance (`src/grader.js`).
- **MINI-MIIS Interpreter & Trace Engine:** Custom tokenizer and strict left-to-right evaluator with leading-numeric string coercion and step-by-step execution trace (`src/miis/`).
- **Elo Difficulty Calibration & Weakness Analytics:** Updates per-topic Elo ratings, targets ~70% Zone-of-Proximal-Development difficulty (`src/adaptive/elo.js`), and tracks weakest topics (`src/analytics/weakness.js`).

## Architecture

```mermaid
flowchart LR
  UI["index.html + app.js"] --> SM["exam/stateMachine.js (Pure Reducer)"]
  UI --> GEN["generators/ (sprint, series, wordProblems)"]
  UI --> MIIS["miis/ (lexer + interpreter)"]
  SM --> GR["grader.js (Exact-Entry Parser)"]
  GEN --> RNG["rng.js (Seeded Mulberry32)"]
  UI --> ELO["adaptive/elo.js"]
  UI --> AN["analytics/weakness.js"]
```

| Module | Responsibility |
| :--- | :--- |
| `src/rng.js` | FNV-1a seed hashing and deterministic Mulberry32 PRNG |
| `src/grader.js` | Exact-entry parser (`3/8`, `37.5%`, `$1,200`) and float tolerance grading |
| `src/generators/sprint.js` | Procedural mental arithmetic (`×5`, `×25`, `÷25`, eighths, diff-of-squares) |
| `src/generators/series.js` | Finite-difference sequence predictor, mod-26 letter shifts, series generator |
| `src/generators/wordProblems.js` | Parameterized work-rate, pipes, age-shift, meeting-point, and mixture builders |
| `src/logic/constraints.js` | LSAT-style ordering validator and backtracking solver |
| `src/miis/lexer.js` & `interpreter.js` | Tokenizer, left-to-right evaluator, and variable-trace runner |
| `src/exam/stateMachine.js` | Pure state reducer for timers, skipping, pacing, and `+1/-1` scoring |
| `src/adaptive/elo.js` | Per-topic Elo skill calibration targeting ~70% success |
| `src/analytics/weakness.js` | Topic accuracy/speed aggregation with injectable storage adapter |

## Running Locally & Testing

* **Open the app:** Double-click `index.html` (works directly over `file://` with zero build step) or serve the folder with any static HTTP server.
* **Run unit tests (Node 18+):**
  ```bash
  npm test
  ```

## Design Decisions

* **Deterministic Seeded RNG:** Injecting `createRng(seed)` into every generator keeps exam runs reproducible and lets unit tests assert exact generated questions.
* **Pure Exam Reducer & Injectable Storage:** Separating `reduceExam(state, action)` and `storage` from the DOM lets all 11 core modules run identically in browser (`window.PrepPulse`) and Node (`module.exports`) with zero external dependencies.
* **UMD Modules Without Build Tooling:** Opening `file://` blocks ES module `import` across local files in browsers; lightweight UMD wrappers allow zero-bundler execution everywhere.

## Resume Bullets

* Built **PrepPulse**, a zero-dependency adaptive technical & quantitative interview simulator in modular JavaScript across **11 UMD core modules** (`rng`, `grader`, procedural generators, backtracking constraint solver, MIIS interpreter, exam state machine, Elo adapter, and telemetry analytics).
* Implemented a **custom tokenizer and left-to-right expression interpreter** with leading-numeric string coercion and step-by-step state tracing to model proprietary assessment languages.
* Designed a **pure state-machine exam engine** and **Elo-calibrated difficulty selector** targeting ~70% success across 6 timed assessment modes, backed by **52 automated unit tests** (`node --test`) and `localStorage` weakness analytics.

## Deploy to GitHub Pages

1. Push `capstone/preppulse/` to a GitHub repository (or set it as your Pages source folder).
2. In **Settings &rarr; Pages**, select **Deploy from a branch** and point to the folder containing `index.html`.
3. Add the live Pages URL to your resume and test links.

*(License: MIT — add a `LICENSE` file if publishing publicly.)*
