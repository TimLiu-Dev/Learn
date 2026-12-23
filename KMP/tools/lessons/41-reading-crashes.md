title: Find the cause of a crash
win: go from a crash report to the line of Kotlin that caused it, on both phones.
minutes: 40
read: Debugging Kotlin/Native, section "Debug iOS applications" | https://kotlinlang.org/docs/native-debugging.html
also: [Diagnosing issues using crash reports](https://developer.apple.com/documentation/xcode/diagnosing-issues-using-crash-reports-and-device-logs)
also: [R8 and app optimization](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization)
also: [CrashKiOS](https://crashkios.touchlab.co/), which sends Kotlin crashes from iOS to common crash tools
---
Release builds do not contain names, only addresses. Turning an address back into `SyncEngine.kt:42` is called *symbolication*, and it needs a file that you only get **when you build**. If you lose it, the report stays unreadable for ever.

| | Android | iOS |
|---|---|---|
| The file | `mapping.txt` from R8 | `.dSYM` |
| Where it comes from | `build/outputs/mapping/release` | the Xcode archive |
| Must match | this exact version | this exact build, by UUID |

So CI uploads both to the crash tool with every release. Compare the UUID with `dwarfdump --uuid` if a report stays unreadable.

A **static** Kotlin framework puts its symbols into the app's own dSYM. A **dynamic** one has a separate dSYM, and people forget to upload it.

## Reading an iOS crash that started in Kotlin

```text
Exception Type:  EXC_CRASH (SIGABRT)
Thread 0 Crashed:
0  libsystem_kernel.dylib   __pthread_kill
1  libsystem_c.dylib        abort
2  FieldNotes               konan::abort()
3  FieldNotes               TerminateWithUnhandledException
```

It says only that a Kotlin exception was not caught. The message and the Kotlin stack were printed to the console, and the crash report does not include them. That is why you install a hook or a tool like CrashKiOS, which sends the exception itself.

Two common causes: a Kotlin function that throws without `@Throws` was called from Swift, or a coroutine failed in a scope with no handler.

## A method for bugs you cannot repeat

1. **Collect.** Which versions, which phones, since when? "Only iOS 26, since 3.2" is half the answer.
2. **Say what you believe**, so that it can be wrong: "It happens when the token expires during a sync."
3. **Find a test that would prove you wrong.** Often it is a unit test with a fake that fails at the right moment.
4. **Change one thing.** If the bug goes and you do not know why, it will be back.
5. **Leave a test behind**, and a log line you wish you had had.

`git bisect` finds the commit that broke something in about ten steps for a thousand commits.

:::gaps report failures that would otherwise be lost
```kotlin
val handler = [[CoroutineExceptionHandler]] { _, error ->
    crashReporter.report(error)
}
val appScope = CoroutineScope([[SupervisorJob()]] + Dispatchers.Default + handler)
```
hint: One of these is a special handler that sits in the scope's context.
hint: A failure in one job must not stop all the others in the app's scope.
why: The handler is the last stop for errors from `launch`. It does not see errors from `async`, because those wait for someone to call `await`. It is a safety net and does not replace handling errors where they happen.
:::

:::quiz iOS crash reports show addresses such as 0x1045f3a2c. What is missing?
- A debug build, which has to be sent to all users | You never ship debug builds for this.
* The dSYM that belongs to that exact build | Right. Upload it from CI with each release. The UUIDs must match.
- A newer phone, as old ones cannot store any names | The phone never has the names. The dSYM does.
:::

:::quiz A fix makes the bug disappear, but nobody can say why. What now?
* Keep going until you can explain the cause | Right. A bug that you do not understand has only moved.
- Merge it now, because the users are waiting for it | Perhaps, to stop the damage. But the ticket stays open.
- Revert it, since unexplained changes are not good | It may help users today. The missing piece is the explanation.
:::
