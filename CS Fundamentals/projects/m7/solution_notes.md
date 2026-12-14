# M7 · Legacy Rescue: notes on the reference solutions

Open this after your checker is green. It explains how `solution_java/` and `solution_kotlin/` got
from the legacy to where they are: the pull requests, in order, and the three decisions worth an ADR.

Both solutions pass all five checker stages and have 55 unit tests each:

```
cd solution_java   && ./gradlew test installDist && java ../check/Check.java build/install/libbatch/bin/libbatch
cd solution_kotlin && ./gradlew test installDist && java ../check/Check.java build/install/libbatch/bin/libbatch
```

## Where things ended up

```mermaid
flowchart LR
    subgraph adapters
        CLI[CommandLine<br/>--today, file]
        FILE[FileEventSource<br/>+ LegacyCsv]
        OUT[PrintStream output]
        CLOCK[Clock.fixed from --today]
    end
    subgraph application
        BS[BatchService<br/>use case]
        CP[Command.parse]
        REP[Reports]
        ACT[ActivityLog]
        P1([EventSource port])
        P2([Output port])
    end
    subgraph domain
        LIB[Library<br/>aggregate]
        PLAN[Plan]
        MONEY[Money]
        ML[Member, Loan]
    end
    MAIN[Main<br/>composition root] --> CLI & FILE & OUT & CLOCK & BS
    FILE -. implements .-> P1
    OUT -. implements .-> P2
    BS --> P1 & P2 & CP & REP & LIB
    REP --> ACT & LIB
    LIB --> PLAN & MONEY & ML
```

Arrows point at what a module depends on. Nothing in `domain` imports anything outside it, and
`application` knows ports, not files or consoles: the dependency rule from L58.

| Legacy | Reference |
|---|---|
| `LibrarySystem`, 880 lines, all static | `Library` (rules), `BatchService` (use case), `Reports` (read side) |
| Five copy-pasted plan if-chains + a `Constants` that disagreed | `enum Plan` |
| `long` cents in most places, a `double` in PAY | `Money` (Java record / Kotlin value class) |
| `System.out`, `FileReader`, `new Date()`, `LocalDate.now()` inside the rules | `Output`, `EventSource`, `Clock`, all passed in by `Main` |
| `ERR` printed from 40 places | `throw new Rejection(reason)`, printed in one `catch` |
| `REPORT ACTIVITY`: members × history re-splits | `ActivityLog` counts as lines are accepted |
| `EmailNotifier`, `LegacyFeeCalculator`, `processAutoRenewals`, `describe`, `CsvUtil.quote`, `MoneyUtil.fmtDollars` | deleted (nothing called them; the golden master proved it) |

## The pull-request plan

Eleven small PRs. Each one keeps the checker's stages 1-3 green (stage 4 from PR 10 on), and is
either a **refactor** (behaviour identical, golden files untouched) or a **behaviour change**
(golden files re-approved in the same PR, with the diff reviewed line by line). Never both.

| # | Kind | Title | What the reviewer checks |
|---|---|---|---|
| 1 | test | Characterise the CSV parser; build runs `./gradlew test` | No `src/main` change at all |
| 2 | behaviour | Finish the `--today` seam: 3 clock reads, timing line to stderr | Golden test goes green; only `Run date`, `overdue N` and `elapsed` lines differ from a raw run |
| 3 | test | Golden master over all `golden/inputs`, parameterised | Fails if any byte changes; still no `src/main` change |
| 4 | refactor | Kill static state: one `LibrarySystem` instance per run; `Main.run(args, out)` | Golden test can run in-process now |
| 5 | refactor | Ports and adapters: `Output`, `EventSource`, `Clock`; `Main` is the only place that wires them (ADR-002) | No `System.out` or `java.io.File` below `Main` |
| 6 | refactor | `Plan` and `Money`; the five if-chains go. PAY *still* uses the double, isolated in one `legacyCents()` | Golden files untouched; `legacyCents` has a characterisation test that *asserts* 4.35 → 434 |
| 7 | refactor | `Library` aggregate, `Command` + parser, `Rejection`; delete dead code | Golden files untouched; deleted classes had no callers |
| 8 | refactor | `ActivityLog`: O(members × history) → O(history) once | Checker stage 5 time drops from minutes to ~2 s; golden files untouched |
| 9 | **behaviour** | Fix: PAY credits exact cents (ADR-003) | Test first (`4.35 → 435` fails), then the fix, then re-approve: every changed golden line is a PAY line or a total that follows from one |
| 10 | **behaviour** | Fix: returned or lost on the due date is on time (ADR-003) | Same routine: only `OK return` / `OK lost` lines, balances and totals move |
| 11 | docs | ADRs, architecture diagram, `README` for the next person | |

PRs 9 and 10 are separate because a reviewer can confirm each golden diff only if it has one
cause. If you squash them, a changed balance line could be either fix, or a mistake.

How to review the golden diff in PR 9: `git diff --stat` should touch only `golden/approved/*.out`
and the money code. Then `git diff --word-diff golden/approved/` and read every changed word: it
must be a PAY amount, a balance after a PAY, or a total (`payments`, `owed`, `credit`) further down.
A changed `OK join` line means something else moved.

## ADR-001 · A golden master is the safety net

**Status:** accepted · PR 3

**Context.** Nobody knows all the legacy's rules: the comments lie (`Member.bal` "is in dollars",
the proration "rounds", `EmailNotifier` "is called after every RETURN"), the rules are copy-pasted
with differences, and there are no tests. The finance team reconciles against its output every month.

**Decision.** Before changing structure, pin the program's observable behaviour: stdout and exit
code, byte for byte, for 7 recorded inputs plus 200 seeded generated inputs (the checker's stage 3).
Stderr is free (we moved the timing line there in PR 2). Quirks are preserved until a separate,
deliberate PR changes them.

**Consequences.** Refactors are cheap to verify: run the checker. Quirks we would never design
(case-sensitive activity counts, default-locale upper-casing, truncating proration, WAIVE not
lifting a suspension) are now *specified*. They're listed in ADR-003 as debt. The golden master
can't tell a refactor from a fix, so behaviour changes must be isolated (ADR-003). It also misses
what the inputs never exercise, so the generator deliberately aims at boundaries (returns on and
the day after the due date, amounts like 4.35, ties).

## ADR-002 · Hexagonal layers, with the report text as the use case's contract

**Status:** accepted · PR 5

**Context.** (The project's scenario.) The batch will move from a nightly file to a message queue
next year, which is why the library is paying for this rescue. The god class reads the file, applies the rules and prints, in
the same loop.

**Decision.** Three packages. `domain` (Library, Plan, Money, Member, Loan) depends on nothing.
`application` (BatchService, Command, Reports) owns two ports, `EventSource` and `Output`, and takes a
`java.time.Clock`. `adapters` (file, CSV, command line) implement them, and `Main` is the composition
root. Rules reject with a `Rejection` exception whose message is the reason the batch prints. The
report *text* is formatted in `application`, because the exact text is the contract finance depends
on; an adapter only moves lines. Kotlin and Java use the same layout.

**Consequences.** A queue adapter is one new `EventSource`. The domain is unit-tested without files
or clocks (LibraryTest, PlanTest, MoneyTest). Using an exception for "rule said no" keeps each rule a
straight line of guard clauses, at the cost of control flow by exception; we accept it because a
rejection always ends the line's processing. If a second output format appears (JSON for the
queue), the formatting moves to an output adapter, and this ADR gets superseded.

## ADR-003 · Fix the two known bugs as separate behaviour changes; keep the other quirks

**Status:** accepted · PRs 9 and 10

**Context.** Finance reported two bugs: payments of some amounts credit a cent less (PAY parses with
a `double` and truncates), and items returned on their due date are charged a day's fine (the
`+ 1` in RETURN, copy-pasted into LOST, while REPORT OVERDUE counts correctly). Other oddities are not
reported as bugs, and someone may depend on them.

**Decision.** Fix exactly those two, each in its own PR: a failing test first, the fix, then the
golden files re-approved and the diff reviewed. The fix for the fine goes in one place
(`Plan.daysLate`), which both RETURN and LOST now use. Everything else stays as the legacy does it,
listed here as known debt for the product owner: activity counts ignore lower-case or space-padded
commands; command and plan names are upper-cased with the default locale; the first month's fee
truncates; WAIVE never reinstates a suspended member; RENEW counts the new loan period from the renewal day, not from the old due date.

**Consequences.** Finance sees two release notes, each matching one line in their reconciliation.
The checker's stage 4 now demands both fixes. Every remaining quirk is written down, so changing one
later is a decision, not an accident.

## Kotlin: strangling the Java

`solution_kotlin` has the same architecture, reached by replacing the Java one piece at a time
behind the golden master, in a project that compiles both languages (Kotlin compiles first and can
see the Java; then javac compiles the Java against the Kotlin classes):

1. **Leaves first.** `Plan` and `Money` in Kotlin, called from the Java `LibrarySystem`. While Java
   still calls `Money`, keep it a plain class: functions that take or return an inline value class
   get mangled names, which Java can't call without `@JvmName`
   ([Kotlin docs: inline value classes, Mangling and Calling from Java code](https://kotlinlang.org/docs/inline-classes.html#mangling)).
   It became a `@JvmInline value class` once the last Java caller was gone.
2. **Then the aggregate**, `Library`, with the Java god class reduced to parsing and printing.
3. **Then the use case and adapters**, and `Main.kt`. Delete the Java `Main` in the same PR that
   switches `mainClass` to `libsys.MainKt`.
4. **`LegacyCsv` stays Java.** It was already small, characterised and correct. Converting it
   would be churn with no benefit. Kotlin calls it and sees `(Mutable)List<String!>!` (L9's
   platform types).

Three places where Kotlin's defaults differ from the Java they replaced, all caught by the golden
master or the fuzz inputs, and all commented in the code:

- `"x".uppercase()` uses `Locale.ROOT`; Java's `toUpperCase()` uses the default locale.
- `"a,b,".split(",")` keeps the trailing empty string in Kotlin; Java's `split` drops it.
- `String.trim()` in Kotlin removes Unicode whitespace; Java's removes characters `<= ' '`.

## What the checker's reference is

`check/reference/` is the legacy *after PR 2*: identical to the starter except the three clock
reads (`Run date` uses `today`, the summary's overdue count uses `today`, and `elapsed` goes to
stderr). The checker compiles it, makes the two bug-fix variants (and a fast variant for stage 5)
by exact text patches, and runs it in-process with a fresh class loader per run, which is how it
copes with the static state. `tools/record_golden.sh` regenerates `golden/legacy/`;
`tools/verify_bugs.sh` proves each seeded bug in `bugs/` fails the checker.
