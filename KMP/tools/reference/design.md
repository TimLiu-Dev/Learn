title: Design, review and interviews
---
## 45 minutes of system design

| Minutes | Do | Say |
|---|---|---|
| 0–8 | ask | "Who uses it, how many, offline, what is out of scope?" |
| 8–12 | set limits | "New data within 5 s, the list opens in 1 s." |
| 12–22 | draw | UI, state, sync, storage, server |
| 22–38 | go deep | the hardest part |
| 38–45 | doubt | "This breaks first. I would measure that." |

Form of a good answer: **X, because Y, and it costs us Z. If W were true, I would change it.**

## Questions that find weak designs

- What does the user see in the first second, and what offline?
- What if it happens twice? What if it stops halfway?
- Two devices, one item: who wins, and who is told?
- How does a phone catch up after a week?
- How do you find out that it is broken? How do you turn it off?

## Review comments

| Label | Meaning |
|---|---|
| **Blocking** | wrong, unsafe, or impossible to undo |
| **Suggestion** | better, but you decide |
| **Question** | I do not understand it yet |

KMP checks: tried on iOS? public API changed? library for all targets? can an exception reach Swift? cancellation swallowed?

## ADR template

```text
# N. Decision in one sentence
Status: proposed | accepted, date | replaced by M
## Context      what is true now, with numbers
## Decision     what we do
## What it costs   what gets worse, and who feels it
## We will think again when   the fact that would change our mind
```

## Stories for interviews

Situation, task, **what I did**, result. Prepare five: a hard bug, a decision you regret, a disagreement, helping somebody, something you finished.
