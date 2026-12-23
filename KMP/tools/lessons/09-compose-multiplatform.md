title: Compose on the iPhone
win: explain what draws your UI on iOS, and write a screen for both phones.
minutes: 35
read: Compose Multiplatform and Jetpack Compose | https://kotlinlang.org/docs/multiplatform/compose-multiplatform-and-jetpack-compose.html
also: [Shared UI architecture](../../Android/lessons/0062-compose-multiplatform-shared-ui-architecture.html) in your Android course
also: [Compose sheet](R:compose)
---
Compose Multiplatform takes the Compose you know and runs it on iOS. The API is the same: `@Composable`, `remember`, `Modifier`, `LazyColumn`. What differs is underneath.

## Who draws the pixels?

On **Android**, Compose uses Android's own canvas. On **iOS**, Compose brings a drawing engine called Skia, which draws into one Metal layer inside a normal view controller. The button is not a `UIButton`. It is pixels that behave like a button.

That explains a lot:

- It looks the same on both phones, because the same code draws it.
- The app is larger, because the engine is included.
- New iOS looks do not appear by themselves. A system control that changes in the next iOS stays as you drew it.
- Text fields, scrolling and accessibility have to be connected to iOS on purpose. JetBrains has done this, but test them on a real phone.

SwiftUI is different again: much of it is drawn by Apple's own controls, so it follows iOS changes automatically. That is the trade.

## The way in

:::file 1-junior-tally/shared/src/iosMain/kotlin/dev/tally/MainViewController.kt | @Suppress | ComposeUIViewController

`ComposeUIViewController` is the frame. Swift puts it on screen, as you saw in [lesson 3](L3).

## Write the screen without a ViewModel

Give a screen its state and callbacks as parameters:

```kotlin
@Composable
fun HabitsScreen(
    state: HabitsState,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onOpen: (String) -> Unit,
)
```

Now a preview or a test can show any state in one line, with no database and no ViewModel. The route that owns the ViewModel sits one level up.

## Keys

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/ui/M4HabitsScreen.kt | LazyColumn { | }

Without `key`, Compose remembers rows by position. Delete the first row, and the second one inherits its checkbox animation and scroll position. With a key, state follows the item.

:::gaps connect the state to the screen
```kotlin
@Composable
fun HabitsRoute(viewModel: HabitsViewModel) {
    val state [[by]] viewModel.state.[[collectAsStateWithLifecycle]]()
    HabitsScreen(
        state = state,
        onAdd = viewModel[[::]]onAdd,
        onToggle = viewModel::onToggle,
        onOpen = { },
    )
}
```
hint: `by` unwraps a `State<T>`, so you can use the value directly.
hint: The lifecycle-aware collector stops while the app is in the background.
why: The route owns the ViewModel, and the screen only sees data. In the background the collector stops, and `WhileSubscribed` then stops the work behind it.
:::

:::quiz Apple redesigns the system switch in the next iOS. What happens to a Material `Switch` in your shared UI?
- It changes too, since iOS draws the control | iOS does not draw it. Skia does, from Compose's own code.
* It looks the same until you change the code | Right. Compose draws it. To get the system control, embed the native one, as in lesson 31.
- It stops working until you rebuild the app | The control does not depend on the system switch at all.
:::

:::quiz Why should `HabitsScreen` receive state and not a ViewModel?
- A ViewModel cannot be used in `commonMain` | It can. Tally's lives there.
- Composables recompose faster without classes | Speed is not the reason. A stable ViewModel parameter is fine for performance.
* Previews and tests can show any state directly | Right. You can check "loading" or "empty" without building the whole app.
:::

:::steps Do it now
- Start milestone 4 of [Tally](P:1-junior-tally/README.md): show the list and the empty state.
- The ViewModel stays empty until lesson 13. So in `App.kt`, pass sample data for now: `state = HabitsState(isLoading = false, rows = listOf(HabitRow("1", "Read", 3, true)))`.
- Run it on both an emulator and an iPhone simulator. Write down two things that feel wrong on iOS. Then remove the sample data.
:::
