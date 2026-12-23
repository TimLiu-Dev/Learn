title: Coroutines on two platforms
win: run work in parallel, cancel it safely, and know which thread you are on.
minutes: 40
read: Cancellation and timeouts | https://kotlinlang.org/docs/coroutines-cancellation.html
also: [Structured concurrency](../../Android/lessons/0005-coroutines-structured-concurrency.html) in your Android course, if scopes still feel vague
also: [Coroutine exception handling](https://kotlinlang.org/docs/exception-handling.html)
also: [Coroutines and Flow sheet](R:coroutines)
---
Coroutines behave the same on iPhone as on Android. What you learned carries over. This lesson covers what juniors most often get wrong, since mistakes in shared code now break two apps.

## Dispatchers

| Dispatcher | Android | iOS |
|---|---|---|
| `Main` | main thread | main thread |
| `Default` | background pool | background pool |
| `IO` | large pool for blocking calls | also exists, `import kotlinx.coroutines.IO` |

Old articles say iOS objects must be "frozen" to cross threads. That was the old memory model. It is gone, so close the tab.

A `suspend` function should be **safe to call from the main thread**. If it does something slow, it moves itself with `withContext`. The caller should not have to know.

## Parallel work

```kotlin
suspend fun load(): Screen = coroutineScope {
    val profile = async { api.profile() }
    val alerts = async { api.alerts() }
    Screen(profile.await(), alerts.await())
}
```

`coroutineScope` waits for its children. If one fails, it cancels the other and throws. That is *structured concurrency*: nothing is left running after the function returns.

Catch a child's failure **inside** its `async`. If you put `try` around `await()`, the failure has already cancelled the whole scope.

## Cancellation travels as an exception

When the user leaves a screen, a suspended call throws `CancellationException`. This innocent code breaks it:

```kotlin
try {
    save()
} catch (e: Exception) {      // also catches cancellation
    showError()               // runs for a screen that is gone
}
```

Catch the specific type you expect, such as `IOException`. If you must catch everything, let cancellation out first:

```kotlin
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    showError()
}
```

`runCatching` has the same problem, because it catches everything.

:::drill Load two things at the same time. One failure is fatal and the other is not.
hint: Start both with `async` inside `coroutineScope { }`, then await both.
hint: Put the `try` for the alerts inside its own `async`. Return null, or a pair, to signal the failure.
hint: Two catch blocks: `CancellationException` first, which rethrows, then `Exception`.
why: The failure is handled where it happens, so it never reaches the scope. The profile has no handler, so its failure cancels the alerts and reaches the caller.
:::

:::quiz One of two `async` calls in a `coroutineScope` throws. What happens to the other?
- It finishes, and its result is still used later | Only with `supervisorScope`, or if the failure is caught inside the `async`.
* It is cancelled, and the scope throws the error | Right. Children succeed or fail as a group unless you say otherwise.
- It keeps running after the function has returned | That is exactly what structured concurrency prevents.
:::

:::quiz Why is `runCatching { api.load() }` risky in a ViewModel?
- It is slower than a normal try and catch block | The cost is the same. The behaviour is the problem.
- It only catches errors on the main dispatcher | It catches on any thread, and catches too much.
* It swallows cancellation and treats it as an error | Right. The coroutine carries on after it should have stopped.
:::
