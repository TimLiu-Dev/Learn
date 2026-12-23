title: Reviews and written decisions
win: give a review that helps, and write a decision that people can still understand next year.
minutes: 35
read: Google's code review guide | https://google.github.io/eng-practices/review/
also: [Documenting architecture decisions](https://www.cognitect.com/blog/2011/11/15/documenting-architecture-decisions) by Michael Nygard
also: [Production ownership](../../Android/lessons/0072-junior-to-senior-production-ownership.html) in your Android course
also: [Design and interview sheet](R:design)
---
A mid-level engineer writes good code. A senior engineer makes **other people's** code good, and helps a team decide without a meeting for everything. Both happen mostly in writing.

## A review in the right order

1. **Should this exist?** Read the description. Is there a simpler way?
2. **Is it correct?** Failure, cancellation, two at once, old data, both phones.
3. **Will it stay correct?** Which test would fail if somebody broke it?
4. **Can the next person read it?** Names, size, surprises.
5. **Style.** Leave that to a formatter.

Say how much each comment matters:

> **Blocking:** `runCatching` also catches cancellation here, so leaving the screen shows an error. Could you catch `IOException` instead?
>
> **Suggestion:** `isPending` says more than `flag2`.
>
> **Question:** What happens if the token expires between these two calls?

Each has a reason and a way forward. Ask real questions. You will sometimes be wrong. If something is good, say so and say why. That teaches as well.

Answer within a day. A change that waits for three days costs more than most of the bugs you would find.

## KMP questions that others forget

- Does this work on iOS, or was it only tried on Android?
- Did the public API change? Was that intended?
- Is a new library available for all targets, and who maintains it?
- Can this exception reach Swift?

## Write decisions down

An *architecture decision record* (ADR) is one page. It saves the reason, which the code cannot show:

:::file 3-senior-pulsesync/docs/adr/0001-share-logic-not-ui.md

"What it costs" is the part that makes it honest. If your ADR has no disadvantages, it is an advertisement. Do not edit an old ADR when you change your mind. Write a new one that replaces it.

For larger changes, send an *RFC* (request for comments) **before** you build. Ask for something precise: "I need an answer on the sync rules by Thursday."

:::gaps the bones of a decision record
```text
# 7. Use Room for the notes database
[[Status]]: accepted, 2027-03-02
## [[Context]]
Notes must be searchable offline. The team knows Room.
## [[Decision]]
We use Room 3 with the bundled SQLite driver.
## [[Consequences||What it costs]]
One more KSP run for each target. Changing library later means rewriting the DAOs.
```
hint: The order is: is it valid, what was the situation, what do we do, what follows from it?
hint: The last part lists good and bad effects.
why: In a year someone asks "why not SQLDelight?" and finds the situation at that time. Perhaps it has changed. Then the decision should change too.
:::

:::quiz A colleague's change works but is not how you would write it. What do you do?
- Ask for your version, to keep the code consistent | Taste is not a defect. This costs goodwill and a day.
* Approve it, and offer your idea as a suggestion | Right. Block for real problems only. People will then take your blocks seriously.
- Approve it without a comment, to stay friendly | You lose a chance for both of you to learn something.
:::

:::quiz Why does an ADR need a section on what the decision costs?
- So that the people who disagreed feel included | A pleasant side effect, but not the purpose.
- So that the management can check the total budget | An ADR is about technical effects. It is not a budget.
* So that later readers know when to reconsider it | Right. When the cost grows or the reason disappears, it is time for a new decision.
:::

:::steps Do it now
- Review your own FieldNotes sync engine with the five steps. Write at least one blocking comment.
- Write two ADRs for PulseSync, in `docs/adr`. Ask your teacher to attack them.
- Review one open pull request in a public KMP library. Reading it carefully is enough for the first time.
:::
