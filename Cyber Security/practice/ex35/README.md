# ex35: practice interviews (Lesson 35)

Work in `practice/ex35`. Do each interview on another day, and speak **aloud**. Record yourself with your phone. Listening to it is not pleasant, and helps more than anything else.

## Warm-up: short questions

`python3 ask.py` asks eight of 40 questions, and shows afterwards what a good answer contains. Do it once per day for two weeks.

## Interview A: code review (25 minutes)

1. `PasswordReset.kt`, 15 minutes. 2. `ShareActivity.kt`, 10 minutes.

For each file: purpose, worst finding first, effect, repair. Then `answers.md`.

## Interview B: threat model (20 minutes)

"We rent out electric scooters. People find and unlock them with an app, ride, and pay per minute. How would you attack us, and what would you protect first?" Paper, pen, and the plan with minutes from the lesson. Then `answers.md`.

## Interview C: you (30 minutes)

1. "Tell me about yourself." Two minutes.
2. The story of **two** of your exercises or projects. Two minutes each, then five questions: Why this way? What was difficult? What would you do differently? How do you know that it works? What did you leave out?
3. "Tell me about a disagreement in a team."
4. Your three questions for the company.

## Evaluate yourself

| | 0 | 1 | 2 |
|---|---|---|---|
| Order | jumped around | had a plan, lost it | plan was visible to the end |
| The worst first | not found | found late | first or second |
| Effect | only the name of the bug | "could be dangerous" | what the attacker does and gets |
| Repair | none | general | concrete, and the cheapest one that works |
| False alarms | two or more | one | none, or marked as a guess |
| Honesty | invented something | was unsure in silence | said what you do not know |

From 9 of 12 points in all three interviews, you are ready to apply. In truth, you can start earlier: real interviews are the best practice.

**With your AI teacher:** "Play an interviewer for a mid-level AppSec job with an Android focus. Ask one question at a time, follow up on weak points, and give me the table at the end. Do not be nice."

## Your text for the résumé

Fill it only with things that you have done, and with numbers that you have measured:

```
Application Security, practice project "SplitSafe" (invented product, own repository)
- Wrote a Semgrep rule for missing access checks: __ of __ bugs in unseen code, __ false alarms
- Built __ with __ attack tests in Kotlin
- Reviewed __, reported __ findings with repairs
Before: Android developer, __ years, __ released apps
```

Next to it: a repository with a README that explains in ten lines what is there, how to start the tests, and that it is a practice project. If you publish exercises, publish only your own solutions, and check the history for secrets first (Lesson 27).
