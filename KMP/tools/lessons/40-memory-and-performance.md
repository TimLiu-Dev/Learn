title: Memory and speed
win: find a leak or a slow screen by measuring, then prove that you fixed it.
minutes: 45
read: Kotlin/Native memory manager | https://kotlinlang.org/docs/native-memory-manager.html
also: [Integration with Swift/Objective-C ARC](https://kotlinlang.org/docs/native-arc-integration.html)
also: [Compose performance](https://developer.android.com/develop/ui/compose/performance)
also: [Jetsam and image memory](../../IOS/lessons/0037-image-pipeline-downsampling-and-jetsam-defense.html) in your iOS course
---
"It feels slow" is a complaint. "Opening the list takes 900 ms on a Galaxy A15, and 700 of them are JSON parsing" is a task. Seniors turn the first into the second.

## Two memory systems meet

Kotlin on iOS has a garbage collector: it looks for objects that nobody can reach. Swift counts references. When an object crosses the border, each side keeps a reference to the other's.

A circle **inside** Kotlin is fine. A circle **inside** Swift leaks, so you write `weak`. A circle **across** the border also leaks: neither system can see all of it.

```text
Swift model --> Kotlin subscription --> Swift closure --> Swift model
```

Two habits prevent it: `[weak self]` in closures you give to Kotlin, and an explicit `cancel()`.

A freed object is also not gone at once. The Kotlin part waits for the next collection. If you create many large objects in a loop that calls Apple APIs, wrap the body in `autoreleasepool { }`.

## iOS does not warn you for long

Android's heap has a limit, and you get an `OutOfMemoryError` with a stack trace. iOS **stops the app**, with no exception and no crash report from your crash tool. "The app sometimes just closes" often means memory. Look in Xcode's Organizer for terminations.

Large things are nearly always images or caches without a limit.

## Slow screens in Compose

Compose skips a composable when its parameters are unchanged. It has to be able to tell:

- With *strong skipping*, the default now, unstable parameters are compared by identity. So `items.filter { ... }` in the body makes a new list each time, and the child is drawn again. Use `remember(items)`, or do it in the ViewModel.
- Read fast-changing state as late as possible. `Modifier.offset { IntOffset(0, scroll.value) }` skips recomposition, and `Modifier.offset(y = scroll.value.dp)` does not.

Always measure a **release** build. Debug builds of Compose and of Kotlin/Native are several times slower.

## The tools

| Question | Android | iOS |
|---|---|---|
| What leaks? | LeakCanary, Memory Profiler | Instruments: Leaks, Allocations |
| What is slow? | System Trace, Macrobenchmark | Instruments: Time Profiler |
| What redraws? | Layout Inspector counts | test with a counter |

:::drill Write a cache with a limit in bytes that throws out what was used the longest time ago.
hint: A `LinkedHashMap` keeps the order of insertion. Remove an entry and add it again to make it the newest.
hint: In `put`, first remove the old value and subtract its size. Then check whether the new one fits at all.
hint: While the total is too large, remove the first key of the map.
why: A limit on the number of entries says nothing about memory, because one photo can be larger than a thousand notes. Common code has no access-ordered `LinkedHashMap`, so you do that part yourself.
:::

:::quiz iOS users report that the app "just closes". Your crash tool shows nothing. What is likely?
- The users close the app and do not remember it | Possible once. Not as a pattern in the reviews.
* The system ended it for using too much memory | Right. No exception is thrown, so nothing is reported. Look at images and caches first.
- The crash tool was not added to the shared module | It should catch crashes from Kotlin too. This was no crash.
:::

:::quiz You made a screen 30% faster on your own phone in debug. What can you claim?
- That the screen is now 30% faster for the users | Their phones and their build are different.
- Nothing, as performance cannot be measured at all | It can: release build, a slow phone, many runs.
* Nothing yet: measure a release on a slow phone | Right. Then report the median and the slowest runs, before and after.
:::
