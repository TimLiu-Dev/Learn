title: Test flows and time
win: test debounce, loading and errors in milliseconds, with no flaky waits.
minutes: 40
read: Testing Kotlin flows on Android | https://developer.android.com/kotlin/flow/test
also: [Turbine](https://github.com/cashapp/turbine)
also: [Coroutines and Turbine](../../Android/lessons/0008-testing-coroutines-flows-turbine.html) in your Android course
---
A test with `Thread.sleep(300)` is slow when it passes and fails on a busy machine. `runTest` has a **virtual clock**: `delay(300)` takes no real time, and you decide when it moves.

## Moving the clock

| Call | Effect |
|---|---|
| `runCurrent()` | run everything that is ready now |
| `advanceTimeBy(300)` | move forward, but tasks due at exactly 300 do **not** run |
| `advanceUntilIdle()` | keep going until nothing is waiting |

The second row causes many confusing failures. Advance by 301, or call `runCurrent()` afterwards.

## Turbine reads a flow step by step

```kotlin
val queries = MutableStateFlow("")   // starts blank, so Idle comes first

searchStates(queries, search).test {
    assertEquals(SearchState.Idle, awaitItem())
    queries.emit("pump")
    assertEquals(SearchState.Loading, awaitItem())
    assertEquals(SearchState.Results(listOf("Pump 7")), awaitItem())
}
```

At the end of the block, Turbine **fails if an item was not read**. That is the point: an unexpected extra "Loading" is a bug that users see as a flicker.

## ViewModels need a Main

`viewModelScope` uses `Dispatchers.Main`, which does not exist in a plain test:

:::file 1-junior-tally/shared/src/commonTest/kotlin/dev/tally/M3ViewModelTest.kt | @BeforeTest fun setUp | @AfterTest

## `StateFlow` skips states

If the state changes twice before the collector runs, the test sees only the last value. Do not "fix" the test with a delay. Pause the fake where you want to look, for example with a `CompletableDeferred` that you complete when you are ready.

:::drill Build a search that waits for a pause in typing, cancels old searches and survives a failure.
hint: Trim and `distinctUntilChanged()`, then use `flatMapLatest { text -> flow { ... } }`.
hint: Inside the inner flow: if it is blank, emit `Idle` and return. Otherwise `delay(300)`, emit `Loading`, then search.
hint: Catch the failure **inside** the inner flow and rethrow `CancellationException`. Outside, it would end the search for good.
why: Because `flatMapLatest` cancels the inner flow for each new text, a `delay` inside it is a debounce. Blank text can then answer at once.
:::

:::quiz After `advanceTimeBy(300)`, a task delayed by 300 ms has not run. Why?
- Virtual time is less exact than real time | It is exact. That is what makes it useful.
* Tasks due at exactly that moment are left out | Right. Follow with `runCurrent()`, or advance by 301.
- The dispatcher needs a real delay to wake up | No real time is involved.
:::

:::quiz Turbine fails with "Unconsumed events found". What does it tell you?
* The flow emitted something you did not expect | Right. Decide whether the test missed a step or the code emits too much.
- The test ran too slowly on the build machine | Virtual time does not depend on the machine.
- The flow must be closed by hand in every test | `cancelAndIgnoreRemainingEvents()` exists, but it hides the question.
:::
