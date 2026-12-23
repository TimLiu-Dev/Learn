title: State, ViewModels and one-time messages
win: share a ViewModel whose state never loses a message.
minutes: 40
read: UI events | https://developer.android.com/topic/architecture/ui-layer/events
also: [Common ViewModel](https://kotlinlang.org/docs/multiplatform/compose-viewmodel.html)
also: [StateFlow and SharedFlow](../../Android/lessons/0007-hot-streams-stateflow-sharedflow.html) in your Android course
---
Jetpack's `ViewModel` is multiplatform. The class you know works in `commonMain`, with `viewModelScope`.

## One state, one direction

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/M3HabitsViewModel.kt | data class HabitRow | fun onToggle

The screen draws `state`. User actions call functions. Functions change data, the data flows back as new state. The screen never changes itself.

`stateIn` turns a cold flow into a `StateFlow`:

- `viewModelScope`: stop when the ViewModel is cleared.
- `WhileSubscribed(5_000)`: stop reading storage when nobody is looking, but wait five seconds, so a rotation does not restart everything.
- `HabitsState()`: what to show before the first value.

A `StateFlow` always has a value and skips values equal to the last one. It also **conflates**: a slow reader sees the newest state and may miss ones in between. That is right for state and wrong for a list of events.

## What about "Saved!" messages?

A common pattern sends one-time events through a `Channel`. The problem is delivery. If the screen is between two lifecycles when the event is sent, nobody may be there to receive it. Google's guidance is to treat the message as **state**, and let the screen say when it was shown:

```kotlin
data class SaveState(val isSaving: Boolean = false, val message: String? = null)

fun onMessageShown() = _state.update { it.copy(message = null) }
```

If the phone rotates, the message is still there. It leaves only when the UI confirms it.

## Update safely

`_state.value = _state.value.copy(...)` reads and then writes. Two coroutines can do that at once, and one change is lost. `_state.update { it.copy(...) }` repeats itself until it wins.

:::drill Build the state holder behind a Save button: progress, a message that cannot get lost, and protection from double taps.
hint: Keep a private `MutableStateFlow` and expose it with `asStateFlow()`.
hint: Set `isSaving = true` before `launch`. If you set it inside, a second tap can slip in first.
hint: Rethrow `CancellationException` before you catch other failures.
why: Setting the flag before launching closes the double tap window. The message stays until the UI reports it was shown.
:::

:::quiz A screen rotates at the exact moment a save finishes. Which design always shows the message?
- A `Channel` the screen collects as events | The event may be consumed by the old screen just as it goes away.
- A `SharedFlow` with the default settings | With no replay and no collector, the value is simply dropped.
* A field in the state, cleared once it is shown | Right. State is still there when the new screen starts reading.
:::

:::quiz Why `WhileSubscribed(5_000)` and not `Eagerly`?
* It stops the work when nobody is watching | Right. The five seconds bridge a rotation, so the work does not restart.
- It makes sure each value is delivered once | Sharing strategies control when to start and stop, not delivery.
- It refreshes the data every five seconds | It is a delay before stopping, not a repeat interval.
:::
