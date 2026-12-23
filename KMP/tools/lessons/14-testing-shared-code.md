title: Write tests that catch bugs
win: test shared logic so that breaking the code really breaks a test.
minutes: 40
read: Test your multiplatform app | https://kotlinlang.org/docs/multiplatform/multiplatform-run-tests.html
also: [kotlin.test](https://kotlinlang.org/api/latest/kotlin.test/)
also: [Testing sheet](R:testing)
---
A test in `commonTest` can run on **every** target that has tests switched on. Here that is the JVM and the iPhone simulator, so the same file proves your logic on both. Android's own tests are off by default in a shared module.

| Command | Where it runs | When |
|---|---|---|
| `./gradlew :shared:jvmTest` | your Mac's JVM, in seconds | after every change |
| `./gradlew :shared:iosSimulatorArm64Test` | iPhone simulator, slower | before you push, and in CI |
| `./gradlew :shared:allTests` | every target with tests switched on, with one report | before a release |

Use `kotlin.test` in common code. JUnit exists only on the JVM. For the same reason, test names with spaces in backticks are best avoided in common code: they are not valid for every target.

## The shape of a good test

:::file 1-junior-tally/shared/src/commonTest/kotlin/dev/tally/M1StreakTest.kt | class M1StreakTest | }

Each name says a rule. When `today_still_open_keeps_the_streak` fails, you know what broke before reading any code. A small helper keeps the noise out, so each line shows only what matters.

## Would the test notice?

Coverage tells you that a line **ran**, not that anyone checked it. The better question: *if I broke this line, would a test fail?* Try it by hand. Change `today - 1` to `today`, or `>` to `>=`, and run the tests. If all stay green, you found a hole.

Bugs gather at edges, so test these on purpose:

- nothing, one, many
- just below, exactly at, just above a limit
- duplicates, and the wrong order
- the thing that is missing

## Time and randomness

A function that reads the clock gives another answer tomorrow. Pass the clock in, as Tally does with `Today`, and the test decides what day it is.

:::drill Turn the job around: you write the checks, and the drill runs them against one correct function and six broken ones.
hint: Start with the examples in the comment. The third one, a missed day, catches a common bug.
hint: Try days in a jumbled order, duplicated days, an empty list, and a tick in the future.
hint: Is an older, longer run ever counted by mistake? Use a list with a gap in it.
why: Each check exists because it kills a broken version that the others let through. A check that kills nothing is only noise.
:::

:::quiz Coverage is 95%, yet a wrong limit reached users. How is that possible?
* The line ran in a test, but nothing checked it | Right. Coverage counts execution. Only an assertion can notice a wrong result.
- The bug must be in the 5% that is not covered | Perhaps, but a covered line with a weak assertion hides bugs just as well.
- Coverage tools do not work on shared modules | They do, for example Kover on the JVM target.
:::

:::quiz A test passes on the JVM and fails on the iPhone simulator. What does that mean?
- The simulator is unreliable, so run it again | It may be flaky, but do not start there. Differences between targets are real.
- Shared tests are only meant to run on the JVM | Running on every target is the whole point of `commonTest`.
* The two targets differ, and users would see it | Right. Dates, regular expressions and number formats are the usual suspects.
:::
