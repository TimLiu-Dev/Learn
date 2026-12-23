title: Testing
---
## Which test?

| Question | Tool | How many |
|---|---|---|
| Is the rule right? | `kotlin.test` in `commonTest` | many |
| Are states and timing right? | `runTest`, Turbine | some for each ViewModel |
| Is the SQL right? | Room in memory, on the JVM | some for each DAO |
| Are URLs, JSON and errors right? | Ktor `MockEngine` | some for each API |
| Does the screen react? | Compose UI test | a few for each screen |
| Does the app work? | Maestro, or by hand | one main path per platform |

## Skeletons

```kotlin
@Test fun loads() = runTest {
    viewModel.state.test {
        assertEquals(State(isLoading = true), awaitItem())
        repository.list.value = notes
        assertEquals(State(notes = notes), awaitItem())
    }
}
```

```kotlin
@BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
@AfterTest fun tearDown() = Dispatchers.resetMain()
```

```kotlin
@Test fun shows_notes() = runComposeUiTest {      // androidx.compose.ui.test.v2
    setContent { NotesScreen(state, onToggle = {}) }
    onNodeWithText("Pump").assertIsDisplayed()
}
```

## The virtual clock

- `advanceTimeBy(300)` does not run tasks due at exactly 300. Add `runCurrent()`.
- `advanceUntilIdle()` never returns if something repeats for ever in the test's own scope. Use `backgroundScope` for it.
- `delay` inside `withContext(Dispatchers.IO)` takes **real** time. Pass dispatchers in.

## Is it a good test?

- Its name states a rule.
- It fails when you break the code. Try it.
- It checks a result, not a call.
- It passes in any order, and a thousand times in a row.
