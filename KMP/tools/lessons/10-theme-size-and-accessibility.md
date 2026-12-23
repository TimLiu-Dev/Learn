title: Themes, sizes and accessibility
win: make one screen work in dark mode, on a tablet, and with a screen reader.
minutes: 30
read: Accessibility in Compose Multiplatform | https://kotlinlang.org/docs/multiplatform/compose-accessibility.html
also: [Compose accessibility](https://developer.android.com/develop/ui/compose/accessibility)
also: [iOS accessibility support](https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html)
---
Three things users notice at once and juniors usually add last. In shared UI you do them once and both phones benefit.

## Theme: use roles, not colours

:::file 1-junior-tally/shared/src/commonMain/kotlin/dev/tally/ui/Theme.kt | private val Light | MaterialTheme(

Inside screens write `MaterialTheme.colorScheme.primary`, never `Color(0xFF1B6B4A)`. A role has a light and a dark version. A fixed colour has one, and it will be unreadable in the other mode.

*Dynamic colour*, which takes colours from the wallpaper, exists only on Android. If you want it, put it in `androidMain` and give iOS a fixed scheme.

## Size: ask how much room there is

Do not ask "is this a tablet?" A tablet in split screen can be narrower than a phone. Ask how wide **your space** is:

```kotlin
BoxWithConstraints {
    if (maxWidth < 600.dp) NoteList(onOpen)
    else Row { NoteList(onOpen, Modifier.width(320.dp)); NoteDetail(selected) }
}
```

Material calls under 600 dp *compact*, and 600 to 840 dp *medium*. Text size matters too. Users can double it, so never fix the height of something that contains text.

Keep content clear of the notch and the keyboard. `Scaffold` gives you its padding, and `Modifier.imePadding()` lifts a field above the keyboard.

## Accessibility: say what it is

A screen reader (TalkBack, VoiceOver) reads the *semantics tree*. Compose builds it from your UI and passes it to both systems. A bare checkbox is read as "checkbox, not checked". Which one?

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/ui/M4HabitsScreen.kt | val action = | Row(
:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/ui/M4HabitsScreen.kt | Checkbox( | }

Now it says "Mark Read done today". Four habits cover most problems:

1. Every icon button has a description. A purely decorative image has `null`.
2. Touch areas are at least 48 dp.
3. Colour is never the only signal. Add a word or a shape.
4. Turn the screen reader on and do your main task with your eyes closed.

:::gaps an icon button that a screen reader can use
```kotlin
IconButton(onClick = onDelete, modifier = Modifier.size([[48]].dp)) {
    Icon(
        Icons.Default.Delete,
        [[contentDescription]] = "Delete ${habit.name}",
        tint = MaterialTheme.[[colorScheme]].error,
    )
}
```
hint: The smallest comfortable touch area, in dp, is just under 50.
hint: The colour comes from a role in the theme, not from a number.
why: The label names the habit, so a list of ten delete buttons does not sound like the same button ten times.
:::

:::quiz Your layout checks `isTablet` to show two columns. When does that go wrong?
- When a tablet uses dark mode in the evening | Dark mode changes colours, not the space you have.
* When the app gets a narrow half of the screen | Right. It is still a tablet, but there is no room for two columns. Measure the space.
- When the phone has a very high pixel density | Sizes in dp already take density into account.
:::

:::quiz A row shows a red dot when a sync failed. What is missing?
- A brighter red so that the dot is easy to see | Many people cannot tell red from green, however bright it is.
- An animation so that people notice the change | Movement alone still says nothing to a screen reader.
* Words that say it failed, for eyes and for ears | Right. Text helps colour-blind users, screen readers and everyone else.
:::

:::steps Do it now
- Give Tally's checkboxes their spoken labels. The milestone 4 test checks them.
- Put the sample data from [lesson 9](L9) back for a moment. Turn on TalkBack or VoiceOver and find the checkbox without looking.
- Set the largest font size and look for cut-off text.
:::
