title: The Swift you need
win: read the Swift in a KMP app and spot the mistakes that crash it.
minutes: 30
read: The Swift Programming Language: a Swift tour | https://docs.swift.org/swift-book/documentation/the-swift-programming-language/guidedtour/
also: Your iOS course: [types](../../IOS/lessons/0002-swift-types-and-mutability.html), [value and reference](../../IOS/lessons/0003-value-vs-reference-types.html), [memory](../../IOS/lessons/0004-arc-and-memory-safety.html), [enums](../../IOS/lessons/0006-enums-and-pattern-matching.html)
also: [Kotlin and Swift side by side](R:swift)
---
Kotlin and Swift look alike, which helps and misleads. A mid-level KMP engineer reads Swift every week. Learn the similar parts quickly and give your attention to the three that differ.

## Mostly the same

| Kotlin | Swift |
|---|---|
| `val` / `var` | `let` / `var` |
| `String?`, `?.`, `?:` | `String?`, `?.`, `??` |
| `x ?: return` | `guard let x else { return }` |
| `when (x) { ... }` | `switch x { ... }` |
| `interface` | `protocol` |
| `suspend fun load()` | `func load() async throws` |
| `list.map { it.name }` | `list.map { $0.name }` |

## Difference 1: structs are copied

A Kotlin `data class` is an object. Two variables can point at the same one. A Swift `struct` is a **value**: assigning it makes a copy.

```swift
struct Counter { var count = 0 }
var a = Counter()
var b = a
b.count = 5
print(a.count)   // 0, because b is a copy
```

SwiftUI views are structs, created and thrown away all the time. State that must survive belongs in `@State` or in a class.

## Difference 2: no garbage collector

Swift counts references to each object and frees it when the count reaches zero. If two objects hold each other, the count never reaches zero and both leak. Closures cause most of these leaks, because a closure holds what it uses.

```swift
subscription = client.observe { [weak self] state in
    self?.state = state
}
```

`[weak self]` means "do not keep me alive". Without it, the model holds the subscription, the subscription holds the closure, and the closure holds the model.

Kotlin's side of the framework *is* garbage collected. A loop that crosses the border may never be freed by either system. [Lesson 40](L40) returns to this.

## Difference 3: errors must be declared

Every exception in Kotlin is unchecked. Swift needs to know. A Kotlin `suspend` function reports cancellation to Swift, but **any other exception stops the app** unless you declare it:

```kotlin
@Throws(IOException::class, CancellationException::class)
suspend fun load(): List<Note>
```

:::gaps receive updates without leaking
```swift
@MainActor @Observable
final [[class]] NotesModel {
    private(set) var notes: [Note] = []
    private var subscription: Subscription?

    func start() {
        subscription = client.observe { [[[weak self]]] newNotes in
            [[self?]].notes = newNotes
        }
    }
    func stop() {
        subscription?.[[cancel()]]
        subscription = nil
    }
}
```
hint: State that is shared and must survive belongs in a reference type.
hint: The capture list is written in square brackets. A weak reference is optional.
why: The model owns the subscription and the subscription owns the closure. Making `self` weak breaks the circle, so the model can be freed.
:::

:::quiz A Kotlin function throws `IllegalStateException`. It has no `@Throws`. Swift calls it inside `do / catch`. What happens?
- The catch block receives it as an NSError | Only declared exceptions are turned into errors that Swift can catch.
* The app terminates and catch is never run | Right. Return a result type for expected failures, and declare what you do throw.
- The call returns nil and execution goes on | Nothing converts an exception into nil.
:::

:::quiz Why does a SwiftUI view keep its counter in `@State` and not in a plain `var`?
* The view is a struct that is often recreated | Right. SwiftUI stores `@State` outside the struct, so the value survives.
- Plain properties are not visible to `body` | `body` can read them. They just start again each time the view is made.
- It makes the counter safe to use on threads | `@State` is about lifetime, not about threads.
:::

:::steps Do it now
- In `projects/3-senior-pulsesync/iosApp/iosApp/iOSApp.swift`, find `guard`, `weak`, `@State` and a trailing closure. Say what each one does.
- Rewrite the `Counter` example as a class and predict what it prints before you check.
:::
