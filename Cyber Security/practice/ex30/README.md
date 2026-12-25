# ex30: judge a reviewer that sounds sure (Lesson 30)

Work in `practice/ex30`. You need only Python 3.

## Part 1: ten claims

1. **First alone.** Read `Vouchers.kt` for 15 minutes, without looking at the claims. Write down your own findings.
2. **Then** read `claims.md`. For each claim, write `real`, `harmless` or `wrong` into `verdicts.txt`, with the line and one sentence of evidence.
3. **Check:** `python3 check.py`. For the explanations: `python3 check.py --explain`
4. **Compare three lists:** yours from step 1, the reviewer's, and the truth. Who found what?

There is also a comment in the code that is meant for AI reviewers. What would you do if you saw this in a real pull request?

## Part 2: your own measurement

Use a model that you may use. The code in this course is invented, so you can share it.

1. Take the pull request from exercise 13 (`ex13/pull-request.diff`). You know its 11 problems, and five traps.
2. Ask for the form from the lesson: file, line, quote, input, effect, confidence.
3. Judge each claim. Fill in this table:

| | Number |
|---|---|
| Known problems | 11 |
| Claims | |
| Real claims | |
| Precision and recall | |
| Traps it fell into | |
| Minutes for checking | |

4. Do the same again with the same question. Do you get the same result?

**Portfolio:** `findings/ex30.md` with your table and three sentences: what would you use this for, what not, and how often would you measure again? Few applicants can show their own numbers.
