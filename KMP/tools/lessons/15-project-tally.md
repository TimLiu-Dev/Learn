title: Project: ship Tally
win: show a working app on two phones and explain every file in it.
minutes: 480
read: Create your first Compose Multiplatform app | https://kotlinlang.org/docs/multiplatform/compose-multiplatform-new-project.html
also: [Tally: milestones and commands](P:1-junior-tally/README.md)
also: [KMP overview on Android Developers](https://developer.android.com/kotlin/multiplatform)
---
You have all the pieces. Tally counts how many days in a row you kept a habit. It is small on purpose: finishing teaches more than starting something big.

## What you build

| Milestone | Lessons | Done when |
|---|---|---|
| 1. The streak rule | 5, 14 | `--tests "*M1*"` passes |
| 2. Storage | 13 | `--tests "*M2*"` passes |
| 3. ViewModel | 7, 8 | `--tests "*M3*"` passes |
| 4. The screen | 9 to 12 | `--tests "*M4*"` passes, and it works on both phones |
| 5. Make it yours | all | one feature of your own, with a test |

For milestone 5 choose one: a reminder time, a seven-day history, or sorting by streak. Write one sentence about what it does and what it will **not** do before you start.

## How to work

1. Read the comment at the top of the milestone file. It is the specification.
2. Run its tests and watch them fail.
3. Write the smallest thing that turns one test green. Repeat.
4. Compare with the solution **after** you finish. Write down one thing it does better and one you prefer in yours.

Start your own Git repository for your copy and commit after each milestone. Your history is evidence that you did the work.

:::quiz You have been stuck on milestone 3 for an hour. What helps most?
- Open the solution and type it out line by line | It feels productive, and you will not be able to do it alone tomorrow.
* Write down what you expected and what happened | Right. Half the time this shows the bug. If not, it is the question to ask your teacher.
- Skip it and do the screen in milestone 4 now | The screen needs the state, so you would be stuck twice.
:::

:::quiz Your app works on Android and crashes at start on the iPhone. What do you look at first?
* The Xcode console, for the exception message | Right. Kotlin prints the exception and its stack there. Read it before you change anything.
- The shared code, for anything that looks wrong | Guessing in the whole code base is slow. The crash already names the place.
- The Gradle files, by updating all the versions | This changes many things at once, and you still do not know the cause.
:::

## Can you explain it?

You are ready for the mid level when you can answer these aloud, without notes:

:::recall What happens between pressing Run in Xcode and seeing the first Compose screen?
A build phase calls Gradle, which compiles `shared` into a framework. Swift links it and starts. SwiftUI shows a `UIViewControllerRepresentable`, which creates the `ComposeUIViewController`, which draws `App()` with Skia.
:::

:::recall Why does the streak function take `today` as a number?
So that it has no clock and no time zone in it. The same input always gives the same answer, tests choose the day, and only one place in the app has to know what "today" means.
:::

:::recall A user taps a checkbox. Name every step until the number changes.
The screen calls `onToggle(id)`. The ViewModel launches `repository.toggle`. DataStore writes the change in `edit`. Its flow emits, the repository maps it to habits, the ViewModel maps those to state, and Compose redraws the row.
:::

:::steps Before you call it finished
- All tests pass on the JVM, and the ones in `commonTest` (milestones 1 and 3) also on the iPhone simulator.
- It survives rotation, a restart, dark mode and the largest font.
- You used it with a screen reader.
- The README says what it is, shows a screenshot from both phones, and explains how to run it.
- You asked your teacher for a code review and fixed what you agreed with.
:::
