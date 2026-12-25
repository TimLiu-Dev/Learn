# ex34: from 34 tickets to one plan (Lesson 34)

You are the only security engineer for ten teams. `ex34/tickets.csv` has all findings of 2026. The product and the teams are invented.

## Part 1: the numbers

Work in `practice/ex34`. You need Python 3.

1. **Read** the titles in `tickets.csv` for ten minutes. Which cause do you see again and again, under different labels?
2. **Test:** `python3 judge.py`
3. **Complete** `starter/report.py`, beginning with the table `CAUSES`.
4. **Run:** `python3 starter/report.py`. Compare with `solution/report.py`.

## Part 2: the paved road

Go one folder up, to `practice`. This part is in Kotlin.

1. **Read** `ex34/starter/src/main/kotlin/ex34/`. Which two functions forgot the check?
2. **Run:** `./gradlew :ex34:starter:test`
3. The easy repair is two more `if`. **Do not do this.** Change `Receipts`, so that nobody can forget the check: it gives out receipts only for a `Membership`, and only the check can create one.
4. **Try the attack yourself:** write a fourth function without a check. What does the compiler say? Then remove it again.
5. **Compare** with `ex34/solution/`. Why is `Membership` not a `data class`?

## Part 3: the plan

Write `findings/ex34.md` with at most one page, and the four headings from the lesson: where we stand, what we will do, what we will not do, what we need.

**Think**

- Seven teams have to change their code for the new `Receipts`. How do you make this attractive for them? What do you take over yourself?
- Old library is a cause with six tickets, but only two teams. What do you do with it?
- Which number would you show the management each month? What would a team do if it wanted to improve only this number?

**Portfolio:** the plan and the paved road together. One shows that you see the pattern, the other that you can build the answer.
