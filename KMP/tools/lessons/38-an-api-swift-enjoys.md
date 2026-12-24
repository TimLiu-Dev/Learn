title: Design an API that others can trust
win: publish shared code whose API is small, stable and pleasant in Swift.
minutes: 50
read: API guidelines for building Kotlin libraries | https://kotlinlang.org/docs/api-guidelines-introduction.html
also: [Binary compatibility validation](https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html)
also: [Explicit API mode](https://kotlinlang.org/docs/whatsnew14.html#explicit-api-mode-for-library-authors)
also: [Semantic versioning](https://semver.org)
also: [Publish as an XCFramework with SwiftPM](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-export.html)
---
Your shared module has customers: the Android team and the iOS team. They judge KMP by your API. A surprise in every release makes them want their own code back.

## Small

:::file 3-senior-pulsesync/pulse-sdk/src/solutions/kotlin/dev/pulse/sdk/M4IncidentsClient.kt | public class IncidentsClient | }

No `Flow`, no `CoroutineScope`, no Ktor type. An iOS developer understands it in a minute. You can replace everything behind it.

It is called `PulseSubscription` because Apple's Combine framework already has a `Subscription`. Check your names against Apple's.

`explicitApi()` in the build makes you write `public` or `internal` on every declaration. It is a little annoying, and that is its job.

## Clear promises

Write down what the signature does not say:

- **Thread:** which thread calls me back?
- **Lifetime:** what do I have to cancel, and what happens if I forget?
- **Errors:** what can go wrong, and how do I find out?
- **After cancel:** can one more callback arrive?

The last question causes real crashes. Swift frees its view model right after `cancel()`.

## Stable

A change is *breaking* if working code stops compiling or running. Some are not obvious:

| Change | Breaks |
|---|---|
| add a parameter with a default value | Swift callers, and compiled Kotlin callers |
| add a case to an enum or sealed type | anyone with a complete `when` or `switch` |
| add a field to a `data class` | its constructor and `copy`; also destructuring, unless the new field is last |
| rename a Kotlin file | for top-level functions: Swift, Java, and Kotlin callers that are already compiled |
| rename a parameter | Swift, where the name is part of the call |

You cannot remember all of this in review, so let the build do it:

```bash
./gradlew updateKotlinAbi   # write the public API to files, and commit them
./gradlew checkKotlinAbi    # fail if the API no longer matches
```

The API files are in Git, so every change to the public API is visible in the pull request. That is a better discussion than "did anyone check?"

Every module you **export** needs this check, not only the umbrella. It records Kotlin's binary API, so it does not notice a renamed parameter. Look for that in review.

**Deprecate before you remove.** Mark the old function with `@Deprecated` and a `ReplaceWith`, keep it for one release or two, then delete it.

## Deliver

In one repository, Xcode calls Gradle, and you are done. If the iOS team has its own repository, they should not need Gradle. Give them a versioned `XCFramework` as a Swift package. CocoaPods is no longer a good start: its central registry was scheduled to become read-only in December 2026.

:::drill Build the bridge that lets plain Swift subscribe to any flow, with clear rules for errors and cancelling.
hint: `scope.launch { try { source.collect { onEach(it) } } catch ... }`, and return a `Subscription` that cancels the job.
hint: Rethrow `CancellationException` first. Only then call `onError` for other exceptions.
hint: Use `e.message ?: "Unknown error"`, so Swift always gets a readable text.
why: An exception that escapes this coroutine would end the iOS app. The bridge is the last place where Kotlin can turn it into something Swift can handle.
:::

:::quiz You add `limit: Int = 50` to a public function. Is this safe for existing users?
- Yes, because the default value covers old callers | Only for Kotlin code that is compiled again.
* No, Swift has no defaults and must pass it now | Right. Add an overload with the old signature, or put options in a small class.
- Yes, provided the parameter is the last one given | The position does not matter to Swift. It has to pass all of them.
:::

:::quiz What is the main value of committing the API dump?
* API changes are visible in every pull request | Right. A diff in `api/` starts the conversation before the merge, not after the release.
- It makes the published framework a bit smaller | It has no effect on the output.
- It writes the documentation for the iOS team | It lists signatures. Threads, lifetime and errors still have to be explained.
:::
