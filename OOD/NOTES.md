# Teaching Notes

## Learner
- Junior Android developer. Goal: mid-level and senior OOD interviews, mid-size and big tech, 2027.
- No lesson started yet (as of 2026-12-22). Start at `0000`.

## Preferences
- **Kotlin first**, in every lesson and lab. Python and Java tabs are secondary.
- Link new ideas to Android code they already know (sealed `UiState`, OkHttp interceptors, `RecyclerView`).

## Conventions
- Lesson order is the "Your Path" table in `index.html`, not the file numbers. `0016` follows `0004`; `0017` follows `0009`.
- Kotlin labs live in `assets/katas/NNNN.js` (starter, solution, tests). `assets/js/runner.js` adds the test harness (`test`, `expectEquals`, `expectThrows`, `race`).
- In kata files, avoid backticks and `${...}`: the text sits in a JavaScript `String.raw` literal.
- Quizzes: 4 questions, equal word counts across options, varied answer positions. The dashboard assumes 4.
- Company claims need a source. Interview reports are single accounts, so say so.
- Versions checked 2026-12-21: Kotlin 2.5.0, Python 3.15, Java 25 LTS.
