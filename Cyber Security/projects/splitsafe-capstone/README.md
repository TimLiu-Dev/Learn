# Capstone: SplitSafe, end to end

The guide with all stages is [Lesson 36](../../lessons/0036-capstone.html). This page is only for looking things up.

| Path | What it is |
|---|---|
| `starter/` | The API with login, groups and payments. `Links.kt`, `Penny.kt` and `Alerts.kt` contain requirements, but no code. Your work |
| `judge/` | 14 tests: normal users, and attacks |
| `incident/` | The practice incident, with a log and cards |
| `solution/` | One possible solution. It also has gaps. Find them in stage 4 |

```
./gradlew :starter:test         # everything that is still open
./gradlew :starter:bootRun      # http://127.0.0.1:8282, only reachable from your computer
```

You need JDK 21 or newer. The other files of the project (login, groups, payments) are finished. They contain solutions for Project 1.

**What was tested:** in the starter, all 14 tests fail. In the solution, all pass. The language model is replaced by a small class, so you need no account and no money. If you connect a real model later, the same tests still count.
