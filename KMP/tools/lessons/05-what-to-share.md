title: Decide what to share
win: draw the line between shared and native code, and defend it.
minutes: 20
read: KMP case studies | https://kotlinlang.org/case-studies/?type=multiplatform
also: [Recommended app architecture](https://developer.android.com/topic/architecture), which carries over almost unchanged
also: [KMP architecture](../../Android/lessons/0060-kotlin-multiplatform-architecture-shared-logic.html) in your Android course
---
KMP does not ask you to share everything. It lets you choose, piece by piece. Choosing well is what separates people who know the syntax from people a team trusts.

## Share what must be the same

Ask one question about each piece: **if the two apps behaved differently here, would it be a bug?**

- Price calculation, sync rules, validation: yes, a bug. Share them.
- How Back works, how a date picker looks, where Share sits: no, users expect their own phone's way. Keep these native, or let the UI library adapt them.

## Two designs that both work

| | Shared logic, native UI | Shared logic and shared UI |
|---|---|---|
| UI | Jetpack Compose and SwiftUI | Compose Multiplatform on both |
| Good when | you have iOS developers, or iOS polish sells the app | a small Kotlin team, many similar screens |
| Costs | every screen is written twice | iOS people work in Kotlin, and some details need care |
| In this course | PulseSync, project 3 | Tally and FieldNotes, projects 1 and 2 |

You can mix them in one app and move screen by screen.

## Keep the centre plain

Whatever you choose, arrange shared code so the important rules know nothing about frameworks:

```text
UI  ->  ViewModel  ->  domain (plain Kotlin)  <-  data (Ktor, Room, DataStore)
```

Tally's rule for a streak has no imports at all. It takes numbers and returns a number:

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/M1Streak.kt | fun Habit.streak | }

There is a small decision in there. Days are plain numbers, so time zones cannot get in. The one place that knows about clocks turns "now" into a number and passes it down. Rules like this run in milliseconds in a test, and they keep working when you replace the database.

:::gaps keep the framework out of the domain
The domain states what it needs. The data layer provides it.
```kotlin
// domain
[[interface]] HabitRepository {
    val habits: [[Flow]]<List<Habit>>
    [[suspend]] fun toggle(id: String, day: Long)
}

// data
class DataStoreHabitRepository(...) : [[HabitRepository]]
```
hint: The domain describes an ability. It does not implement it.
hint: The list changes over time, and a write takes time.
why: The arrow points from data to domain. The ViewModel depends on the interface, so tests can pass a fake and you can swap DataStore for Room later.
:::

:::quiz A team of two Kotlin developers builds a 40-screen internal tool for both phones. What fits best?
* Share the UI as well, with Compose on both | Right. Nobody is there to write 40 SwiftUI screens, and internal tools rarely need perfect iOS polish.
- Share logic only, and write 40 screens twice | A good design with iOS developers. Here it doubles the work for a team that has none.
- Share nothing, and write two separate apps | Every rule and bug fix would be done twice.
:::

:::quiz Which piece is the strongest candidate for sharing?
- The way the Back gesture animates on screen | Users expect their own system's behaviour. A difference here is correct.
* The rule that decides which edit wins in sync | Right. If the phones disagree about this, people lose data.
- The code that asks for camera permission now | The system APIs and the wording differ per platform. Share the decision, not the dialog.
:::

:::recall Without looking: how do you explain to an iOS colleague why the streak rule is shared but the date picker is not?
A streak that differs between phones is a bug, so there must be one version of it. A date picker that differs is what users expect. We share what must be the same and keep what should be different.
:::

:::steps Do it now
- Do milestone 1 of [Tally](P:1-junior-tally/README.md): make `Habit.streak` pass its tests.
- Pick an app on your phone. List three things its two versions must do identically and three that should differ.
:::
