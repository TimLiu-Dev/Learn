title: How Kotlin looks from Swift
win: predict what Swift sees and choose between plain export, SKIE and Swift export.
minutes: 40
read: Interoperability with Swift and Objective-C | https://kotlinlang.org/docs/native-objc-interop.html
also: [SKIE features](https://skie.touchlab.co/features/)
also: [Swift export](https://kotlinlang.org/docs/native-swift-export.html)
also: [Kotlin-Swift interopedia](https://github.com/kotlin-hands-on/kotlin-swift-interopedia), a tested list of what becomes what
also: [Kotlin and Swift side by side](R:swift)
---
The normal framework speaks **Objective-C**, a language older than both. Kotlin goes in, Objective-C headers come out, and Swift reads those. Whatever Objective-C cannot say gets lost on the way.

## What gets lost

| Kotlin | What Swift sees |
|---|---|
| `sealed interface` | unrelated classes, so `switch` needs a `default` |
| `enum class` | a class, not a Swift enum |
| `suspend fun` | `async throws`, but cancelling does not reach Kotlin |
| `Flow<Note>` | an object with `collect` and no `Note` type |
| default arguments | gone: you must pass every one |
| `Int` in a list | `KotlinInt`, a boxed number |
| top-level function | `FileNameKt.function()` |

The first and fourth hurt most. Add a new sealed subtype, and Swift code compiles happily and shows an empty screen.

## Three ways to a better border

**1. A small callback API you design.** No tools. You write a class that offers `observe { }` and `cancel()`, as PulseSync does. It works everywhere and never breaks with a Kotlin upgrade.

**2. SKIE.** A compiler plugin from Touchlab. It adds Swift code to the framework: sealed types become enums you can `switch` over completely, flows become `AsyncSequence`, and cancelling works. It is widely used. The cost is that it has to support your Kotlin version, so it can delay upgrades.

**3. Swift export.** JetBrains' own route, from Kotlin straight to Swift without Objective-C. Suspend functions become `async`, and flows become `AsyncSequence`. It is **Beta** from Kotlin 2.5.0 and needs iOS 18 or later. This course uses 2.4.21, where it is still Alpha. To try it, raise Kotlin and the iOS version on a branch, and read the list of limitations. There is an official guide for moving from SKIE.

```swift With SKIE
for await notes in viewModel.notes {        // Flow<List<Note>>, still typed
    self.notes = notes
}
switch onEnum(of: outcome) {                // the compiler checks every case
case .done(let done): show(done.rejected)
case .tryLater: showOffline()
case .signedOut: showLogin()
}
```

:::gaps make a Kotlin function safe and pleasant for Swift
```kotlin
// 1. Swift can only catch what is declared
@[[Throws]](IOException::class, CancellationException::class)
suspend fun load(): List<Note> = ...

// 2. A better name on the Swift side
@[[ObjCName]]("NotesClient")
class NotesClientImpl

// 3. Keep it out of the framework
@[[HiddenFromObjC]]
fun internalHelper() { }
```
hint: The first is about exceptions. The second and third both mention Objective-C in their name.
hint: "Hidden from" is part of the third.
why: Everything public in the framework is API for the iOS team, and it also makes the framework larger. Hide what they do not need. The last two still need an opt-in for `ExperimentalObjCName` and `ExperimentalObjCRefinement`.
:::

:::quiz You add a third subtype to a sealed class. With the plain framework, what does Swift do?
- It fails to compile until the case is handled | That is what you get with SKIE or Swift export.
* It compiles, and the new case hits `default` | Right. Nobody is warned. It is the strongest argument for better interop.
- It crashes as soon as the framework is loaded | Loading is fine. The new case is just treated as "something else".
:::

:::quiz Your team ships next month. Which interop do you choose in early 2027?
* SKIE or a small callback API you control | Right. Both are proven. The callback API has no tie to the Kotlin version.
- Swift export, because it will be the standard | Perhaps it will. While it is Beta, details may change and limitations remain.
- Rewrite the shared code in Swift just for iOS | That gives up the reason for sharing at all.
:::
