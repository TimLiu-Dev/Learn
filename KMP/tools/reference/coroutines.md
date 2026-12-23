title: Coroutines and Flow
---
## Which one?

| I need | Use |
|---|---|
| one result | `suspend fun` |
| several results over time | `Flow` |
| the current state for a screen | `StateFlow` |
| two things at once, both required | `coroutineScope { async {} }` |
| several things, each may fail alone | `supervisorScope { }` |
| work that outlives a screen | a scope that belongs to the app, passed in |
| only one at a time | `Mutex().withLock { }` |

## Cancellation

```kotlin
try { work() }
catch (e: CancellationException) { throw e }      // always first
catch (e: Exception) { report(e) }
finally { withContext(NonCancellable) { close() } }  // only if closing suspends
```

- Prefer catching one type, such as `IOException`.
- `runCatching` and `catch (e: Exception)` also catch cancellation.
- Long loops without suspension need `ensureActive()`.
- `withTimeout` throws a `CancellationException`. Use `withTimeoutOrNull` if running out of time is a normal result.
- In `onCleared()`, `viewModelScope` is already cancelled.

## Flow operators you will really use

| Operator | Does |
|---|---|
| `map`, `filter`, `onEach` | what you expect |
| `combine(a, b)` | new value when either changes, after both have one |
| `flatMapLatest` | cancels the old inner flow when a new value arrives |
| `debounce(300)` | waits for a pause |
| `distinctUntilChanged()` | drops repeats |
| `catch { }` | errors from **above** it only |
| `retryWhen { cause, attempt -> }` | starts again after an error |
| `stateIn(scope, WhileSubscribed(5_000), initial)` | makes a `StateFlow` |
| `timeout(25.seconds)` | fails after silence. Put `catch` for expected errors **before** it |

## State in a ViewModel

```kotlin
private val _state = MutableStateFlow(UiState())
val state = _state.asStateFlow()

fun onNameChanged(name: String) = _state.update { it.copy(name = name) }   // safe with several writers
```

One-time messages are state too. Clear them when the screen has shown them.
