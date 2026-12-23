title: Navigation 3 and deep links
win: move between screens on both phones and open the right one from a link.
minutes: 45
read: Navigation 3 in Compose Multiplatform | https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html
also: [Navigation 3](../../Android/lessons/0025-jetpack-navigation-3-adaptive-layouts.html) and [deep links](../../Android/lessons/0026-deep-links-shared-element-transitions.html) in your Android course
also: [Universal links](../../IOS/lessons/0031-universal-links-associated-domains-and-app-clips.html) in your iOS course
---
Navigation 3 has one idea: **the back stack is a list, and it is yours**. To open a screen, add to the list. To go back, remove the last item. `NavDisplay` shows whatever is at the end.

:::file 1-junior-tally/shared/src/commonMain/kotlin/dev/tally/ui/App.kt | @Serializable data object HabitList | val goBack

The keys are data. `HabitDetail(id)` carries an **id**, not the whole habit. An object copied into a key would go stale when the habit changes. The screen looks up the current one.

## Why list the keys in `navConfig`?

`rememberNavBackStack` saves the list, so it survives rotation and the system closing your app. Saving needs a serializer for each key. Android has a version of this function that finds them by reflection. iOS does not, so shared code passes a config that lists every key. Forget one, and the screen opens normally, but the app crashes later, when the system saves the state. To test it on Android, open every screen and then send the app to the background.

## A ViewModel for each screen

:::file 2-mid-fieldnotes/shared/src/commonMain/kotlin/dev/fieldnotes/ui/App.kt | entryDecorators = listOf( | }

Without the second decorator, `viewModel()` belongs to the whole app. Opening note 1 and then note 2 would show you note 1's ViewModel.

You will meet **Navigation 2** in existing apps: a `NavController`, a `NavHost`, and `navigate(route)`. It is multiplatform as well. Read it, maintain it, and use Navigation 3 for new code.

## Deep links

A link is text from outside your app, possibly from an attacker. The flow is the same on both phones:

1. The system hands the app a URL. On Android it is in the `Intent`. On iOS it comes through `onOpenURL`.
2. Shared code turns it into a list of keys. This is a plain function.
3. Replace the back stack with that list.

Return a **whole stack**, not one screen. Someone who opens a link to a note and presses Back expects the list of notes, not the end of the app.

A web link (`https://`) opens your app only after your website confirms it, with `assetlinks.json` for Android and `apple-app-site-association` for iOS. Any app can claim a custom scheme such as `fieldnotes://`, so never put anything secret in one.

:::drill Write the shared function that turns a link into a back stack, and refuse everything you do not recognise.
hint: Cut the URL at the first `?` or `#`, then remove a trailing slash.
hint: Check for the two allowed beginnings and take the rest. If neither matches, return `listOf(Home)`.
hint: Split the rest by `/` and compare the pieces: `notes`, an id, and maybe `edit`.
why: Only known shapes get through. `https://fieldnotes.dev.evil.com/notes/1` begins with the right letters but has another host, so it must fail.
:::

:::quiz A detail key holds the entire `Habit` object. What goes wrong first?
* It shows old data after the habit is edited | Right. The key is a saved copy. Pass the id and read the current habit.
- It cannot be stored, since keys must be strings | Any serializable class can be a key.
- It makes the transition animation much slower | The animation does not look inside the key.
:::

:::quiz The app opens from a link to a note. What should the back stack hold?
- Only the note, as that is what they asked for | Back would leave the app at once, which feels broken.
- The previous stack, with the note put on top | Back would lead to a screen from another task that they had forgotten.
* The list first, and then the note on top of it | Right. Back leads to a sensible parent, as if they had walked there.
:::
