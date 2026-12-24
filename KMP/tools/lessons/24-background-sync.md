title: Sync in the background
win: upload changes after the app closes, and know what iOS will not promise.
minutes: 35
read: Using background tasks to update your app | https://developer.apple.com/documentation/uikit/using-background-tasks-to-update-your-app
also: [WorkManager](../../Android/lessons/0041-background-processing-workmanager.html) in your Android course
also: [Choosing background strategies](https://developer.apple.com/documentation/backgroundtasks/choosing-background-strategies-for-your-app)
---
The shared part is done: `SyncEngine.sync()` can run at any time, more than once, without harm. What wakes the app up is different on each phone, and **the promises differ too**.

| | Android WorkManager | iOS BGTaskScheduler |
|---|---|---|
| Will it run? | yes, when its conditions are met | maybe |
| When? | you give conditions and an interval | iOS decides, partly by how often the app is used |
| How long? | about 10 minutes for normal work | about 30 seconds for a refresh |
| After the user swipes the app away? | yes, on most phones | not until the app is opened again |

So design for iOS: **sync when the app opens and after each edit**. Treat background time as a bonus.

## Android

:::file 2-mid-fieldnotes/shared/src/androidMain/kotlin/dev/fieldnotes/platform/AndroidPlatform.kt | class SyncWorker( | }

The result matters. `retry()` tries again with a growing delay. `failure()` ends a one-time request; a periodic one just waits for its next interval. Retrying when signed out would wake the app again and again and never succeed.

The scheduler uses **unique** work, so ten quick edits do not pile up ten uploads side by side.

## iOS

Three pieces must match. If one is missing, nothing happens, so FieldNotes prints the error that iOS returns:

1. `Info.plist` lists the identifier and the `fetch` background mode.
2. Swift registers a handler for the same identifier.
3. Kotlin asks for the next time slot, **every time**. A request is used up when it runs.

:::file 2-mid-fieldnotes/iosApp/iosApp/iOSApp.swift | var body: some Scene | }

When time runs out, iOS cancels the Swift task. That does **not** stop the Kotlin coroutine ([lesson 29](L29)), and an app that keeps working too long may be closed. So the Kotlin side stops by itself after 25 seconds:

:::file 2-mid-fieldnotes/shared/src/iosMain/kotlin/dev/fieldnotes/platform/IosPlatform.kt | suspend fun runBackgroundSync | }

Because `sync()` saves after each note, whatever is finished stays finished.

:::note Test it without waiting for hours
Run on a real phone and edit a note, so that a request is submitted. Pause in the debugger, run Apple's documented command, then **resume**: `e -l objc -- (void)[[BGTaskScheduler sharedScheduler] _simulateLaunchForTaskWithIdentifier:@"dev.fieldnotes.refresh"]`
:::

:::gaps turn a sync result into a WorkManager result
```kotlin
override suspend fun doWork(): Result = when (engine.sync()) {
    is SyncOutcome.Done -> Result.[[success]]()
    SyncOutcome.TryLater -> Result.[[retry]]()
    SyncOutcome.SignedOut -> Result.[[failure]]()
}
```
hint: One of the three means "run me again, but wait longer each time".
hint: Trying again cannot sign the user in.
why: The `when` is exhaustive. If someone adds a new outcome, this file stops compiling until they decide what the worker should do.
:::

:::quiz A product manager wants iOS to upload every 15 minutes. What do you answer?
- Fine, I will set the interval to 15 minutes | There is no interval on iOS. `earliestBeginDate` is only a lower limit.
- Impossible, as iOS allows no background work | It allows some. It just does not promise when.
* iOS decides when. We sync on open and on edit | Right. Say what you can promise, and design so that it is enough.
:::

:::quiz Why must `sync()` be safe to run twice in a row?
* Both systems may stop it and start it again | Right. Work can end halfway at any moment. Starting again must not send anything twice.
- Android always runs each worker exactly twice | It does not, but it may run one again after a stop.
- Two threads are needed to upload quickly enough | Speed is not the point. FieldNotes even allows only one at a time.
:::
