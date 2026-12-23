title: Compose Multiplatform
---
## The same, and not the same

| Android only | In common code |
|---|---|
| `R.string.title` | `Res.string.title` |
| `LocalContext.current` | does not exist: pass in what you need |
| `BackHandler` | `NavDisplay(onBack = ...)`. To stop Back yourself: `NavigationBackHandler` |
| `AndroidView` | `UIKitView` in `iosMain` |
| `hiltViewModel()` | `koinViewModel()` or `viewModel { }` |
| dynamic colour | `androidMain`, with a fixed scheme on iOS |

## A screen in two parts

```kotlin
@Composable fun NotesRoute(vm: NotesViewModel = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    NotesScreen(state, vm::onToggle)
}
@Composable fun NotesScreen(state: NotesState, onToggle: (String) -> Unit) { /* no ViewModel here */ }
```

## Navigation 3

```kotlin
val backStack = rememberNavBackStack(config, NoteList)
backStack.add(Editor(id))                  // forward
backStack.removeAt(backStack.lastIndex)    // back
```

- Keys are `@Serializable`, hold ids, and are listed in the config.
- Add `rememberViewModelStoreNavEntryDecorator()` so that each screen has its own ViewModel.

## Speed

- `key = { it.id }` in every lazy list.
- No sorting or filtering in the body of a composable. Do it in the ViewModel or in `remember`.
- Read scroll and animation values inside a lambda: `Modifier.offset { }`, `graphicsLayer { }`.
- Measure release builds only.

## Before you say "done"

- largest font, dark mode, landscape, keyboard open
- narrow half of a tablet
- TalkBack and VoiceOver
- rotation, and being closed by the system
- iPhone with a notch, and swiping back
