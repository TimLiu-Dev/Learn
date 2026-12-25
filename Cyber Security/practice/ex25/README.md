# ex25: a fuzzer against an importer (Lesson 25)

Run the commands in the `practice` folder.

1. **Read** `ex25/starter/src/main/kotlin/ex25/Amounts.kt`, and guess: which input breaks it?
2. **Run:** `./gradlew :ex25:starter:test`. The error messages show the input and the seed.
3. **Look into the judge** `ex25/judge/FuzzJudgeTest.kt`. This time it is part of the material: `mutate`, the properties, the seed.
4. **Repair** `Amounts.kt`. After each step, look at which failure comes next.
5. **Change the seed:** put `private val seed = 7L` into the judge, and run it again. Still green? Try three others.
6. **Compare** with `ex25/solution/`.

## Your own property

Add one test to the judge: "`parse` gives the same result with and without spaces around the text". Then think of one property for a function from your own project.

## Optional: ZAP on your own computer

This part was not tested with the course. Install [ZAP](https://www.zaproxy.org/download/), and start a server from an earlier exercise, for example exercise 2, on `127.0.0.1`. Use "Automated Scan" with exactly this address. Then compare: which of the bugs that you know did it find, and which not?

**Questions for your notes**

- One of the failures in the starter is a `StackOverflowError`. Why does `catch (e: Exception)` not help?
- Which code in your current project reads a complicated format from strangers?

**Portfolio:** `findings/ex25.md`: the smallest input for each bug, and the normal tests that you made from them.
