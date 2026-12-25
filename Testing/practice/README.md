# Testing practice

Here the code is given and you write the tests. After that a tool called PIT checks your tests: it puts small bugs into the code, one at a time, and runs your tests against each one. A bug that no test notices shows you what is still missing.

## What you need

- A JDK, version 17 or newer. JDK 25 and 26 were tried. No Android SDK, no emulator, no Docker.
- Internet for the first run, because Gradle downloads the libraries.

## Start

1. In Android Studio or IntelliJ IDEA choose **File > Open** and pick this `practice` folder (not the folder above it). Wait until the Gradle sync is done.
   If the sync complains about Java, choose a JDK under **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**.
2. Open the terminal in the IDE and run the first exercise. On Windows write `gradlew.bat` instead of `./gradlew`.

```
./gradlew :kotlin-starter:test --tests '*Ex01*'
./gradlew :kotlin-starter:pitest -Pex=ex01
```

The first command passes. The second one fails with "Mutation score of 62 is below threshold of 100". That is your starting point.

You can also run a test with the green arrow next to it. Warnings about `sun.misc.Unsafe` come from MockK and are harmless.

## Folders

| Folder | What it is |
|---|---|
| `production` | The code under test. Read it, do not change it. |
| `kotlin-starter` | **You work here**, in `src/test/kotlin/exNN`. Every file has a worked example and a TODO list. |
| `kotlin-solution` | Finished tests for the same code. Look later, see below. |

## How to do an exercise

1. Read the comment on the class in `production` and the worked example in the test file.
2. Write the tests from the TODO list. Decide the expected value from the rules, before you run anything.
3. Run your tests until they pass.
4. Run PIT, open the report, and add a test for each surviving mutant that is a real bug.

## Exercises

Both commands take the number of the exercise. For exercise 2:

```
./gradlew :kotlin-starter:test --tests '*Ex02*'
./gradlew :kotlin-starter:pitest -Pex=ex02
```

An exercise is done when every item of its TODO list has a test, all tests pass, and the PIT command ends with BUILD SUCCESSFUL. The last column says what else to check.

| Exercise | Lesson | Goal | Test filter | PIT | Also check |
|---|---|---|---|---|---|
| ex01 bill splitting | [1](../lessons/0001-testing-foundations-and-test-anatomy.html) | First tests with arrange, act, assert | `'*Ex01*'` | `-Pex=ex01` | Every test name says what should happen |
| ex02 shipping fee | [2](../lessons/0002-black-box-test-design.html) | Boundary values and a decision table | `'*Ex02*'` | `-Pex=ex02` | All 8 combinations are in one table |
| ex03 discount rules | [3](../lessons/0003-white-box-coverage-and-mutation.html) | Tests with 100% line coverage that miss bugs: make them strong | `'*Ex03*'` | `-Pex=ex03` | You can say why 100% coverage was not enough |
| ex04 daily streak | [4](../lessons/0004-testable-android-architecture.html) | Replace a hidden clock with `java.time.Clock`, then test midnight | `'*Ex04*'` | `-Pex=ex04` | `LocalDate.now()` without a clock is gone. This is the only exercise where you change the code: `kotlin-starter/src/main/kotlin/ex04` |
| ex05 order states | [5](../lessons/0005-junit5-and-fluent-assertions.html) | `@Nested` groups and parameterized tests | `'*Ex05*'` | `-Pex=ex05` | All 20 pairs of state and event are covered |
| ex06 checkout | [6](../lessons/0006-test-doubles-and-mockk.html) | Write a fake, use MockK, catch an argument, test a declined payment | `'*Ex06*'` | `-Pex=ex06` | The cart is a fake, only the gateway is a mock |
| ex07 search | [7](../lessons/0007-coroutines-flows-and-turbine.html) | A 300 ms debounce and a StateFlow with `runTest` and Turbine | `'*Ex07*'` | `-Pex=ex07` | No `Thread.sleep` anywhere |
| ex08 splitting money | [8](../lessons/0008-tdd-bdd-and-property-testing.html) | Property tests with Kotest | `'*Ex08*'` | `-Pex=ex08` | Three properties, not only examples |
| ex10 orders API | [10](../lessons/0010-mockwebserver-and-network-testing.html) | 200, 401, 429, broken JSON and a timeout against a local web server | `'*Ex10*'` | `-Pex=ex10` | Broken JSON and the timeout have a test: PIT cannot check those two. The score needed is 95, so the bonus is optional |
| ex15 offline payments | [15](../lessons/0015-offline-sync-and-chaos-testing.html) | A retry after a timeout must not charge twice | `'*Ex15*'` | `-Pex=ex15` | The tests look at what the bank charged |
| ex23 flaky tests | [23](../lessons/0023-deflaking-and-determinism-at-scale.html) | Make a flaky test class pass every time | `'*Ex23*'` | `-Pex=ex23` | `./gradlew :kotlin-starter:repeatEx23` says "20 of 20 runs passed" |

### More about ex23

The given tests usually pass in the normal order. Now and then they fail, so do not be surprised if `:kotlin-starter:test` without a filter fails there. `repeatEx23` runs them 20 times in random order. Run number 7 always uses the same order, so you can repeat it alone with `./gradlew :kotlin-starter:ex23Run7`. PIT needs tests that pass, so it refuses to start or fails until you have repaired them.

## How to read a PIT report

Open `kotlin-starter/build/reports/pitest/ex02/index.html` (with your exercise number) in a browser and click through to the class. The threshold message in the terminal looks like a crash, with an exception and "exit value 1". It only means that the score is too low.

The report also shows **line coverage**, the number most teams track. Compare the two numbers in ex03.

- A **mutant** is a copy of the code with one small change, for example `>=` became `>`.
- **KILLED**: at least one test failed. Good, your tests notice this bug.
- **SURVIVED**: all tests still passed. Read the line and ask: which input would give another result now? That input is your missing test.
- **NO_COVERAGE**: no test runs this line at all.
- **TIMED_OUT**: the change made an endless loop. It counts as killed.

Common messages: "changed conditional boundary" means a boundary value is missing. "removed conditional" means one side of an `if` is not checked. "removed call to" means nobody checks the effect of that call. "Substituted 30 with 31" means the exact number is not checked.

Two things to know:

- PIT only knows its own small changes. A score of 100 does not prove that the tests are complete, so follow the TODO list too.
- Some mutants change nothing you could notice, or sit in code that the Kotlin compiler wrote. `build.gradle.kts` leaves those out and says why. These exercises are tiny, so 100 is possible. In a real project nobody should demand 100.

## Compare with the solution

Try for at least 30 minutes first. If you are stuck, read one surviving mutant again, then the lesson, and only then the solution for that one test.

When you are done, compare your file with the finished one:

```
git diff --no-index kotlin-starter/src/test/kotlin/ex02 kotlin-solution/src/test/kotlin/ex02
```

Different is fine. Ask: does the solution have a test that I do not have? Would my test names help somebody who sees them fail? For ex04 compare `src/main/kotlin/ex04` as well.

The solution passes the same commands, for example `./gradlew :kotlin-solution:pitest -Pex=ex02`.

## Libraries

Kotlin 2.4.21, JUnit 6.1.3, AssertJ 3.27.7, MockK 1.14.13, coroutines-test 1.11.0, Turbine 1.2.1, Kotest property 6.3.0, OkHttp and mockwebserver3 5.5.1, PIT 1.31.1 with its JUnit plugin 1.2.3 and the Gradle plugin 1.19.0.

Why AssertJ and not Truth: Spring Boot's test starter already brings it, and it does not pull JUnit 4 into the project, where `org.junit.Test` is easy to import by mistake. The basic form `assertThat(x).isEqualTo(y)` is the same in both.
