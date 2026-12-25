# ex13: review a pull request (Lesson 13)

A colleague added invitations by email and a PDF export. `pull-request.diff` shows the change. `before/` and `after/` contain the full files, so that you can look around. The code is for reading only, it does not run on its own.

**Rules of the product:** only members may see a group. Any member may invite others. An invite code works once and for `valid-days` days. Codes and tokens are secrets.

1. Set a timer for 60 minutes. Make four passes: purpose, doors, source to sink, what is missing.
2. Write your findings into the table in `starter/review.md`. Use [CWE](https://cwe.mitre.org/top25/) numbers. Useful ones: 22, 79, 89, 200, 307, 338, 532, 613, 636, 639.
3. Compare, in the folder `practice/ex13`: `python3 check.py`

   It shows how many problems you found per file, and your false alarms. It does not tell you what is missing. Go back and look again before you open the answers.
4. Read `solution/review.md`. For each problem that you missed, write down which pass should have found it.

**Portfolio:** `findings/ex13-review.md` with your table and the summary for the author. Reviews show how you think, and few applicants have one.
