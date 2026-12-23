title: Kotlin and Swift side by side
---
## Language

| Kotlin | Swift | Careful |
|---|---|---|
| `val x = 1` / `var` | `let x = 1` / `var` | |
| `fun add(a: Int, b: Int) = a + b` | `func add(a: Int, b: Int) -> Int { a + b }` | labels are part of the call: `add(a: 1, b: 2)` |
| `name?.length ?: 0` | `name?.count ?? 0` | |
| `x!!` | `x!` | both crash on null |
| `if (x != null) { }` | `if let x { }` | |
| `val x = y ?: return` | `guard let x = y else { return }` | |
| `data class` | `struct` | a struct is **copied** |
| `class` | `final class` | counted references, no garbage collector |
| `sealed interface` | `enum` with values | |
| `object` | `static let shared` | |
| `companion object` | `static` | |
| extension function | `extension Type { }` | |
| `suspend fun` | `func ... async throws` | |
| `launch { }` | `Task { }` | a `Task` has no parent that waits for it |
| `async` / `await` | `async let` / `await` | |
| `Flow` | `AsyncSequence` | |
| `Mutex` | `actor`, or `Mutex` | |
| `withContext(Dispatchers.Main)` | `await MainActor.run { }` | |
| `interface` | `protocol` | |
| `lateinit var` | `var x: T!` | |

## What Kotlin becomes in Swift

| Kotlin | Plain framework | With SKIE | Swift export (Beta from Kotlin 2.5) |
|---|---|---|---|
| top-level `fun` in `App.kt` | `AppKt.fun()` | global function | function in the module |
| `suspend fun` | `async throws`, no cancelling | cancels properly | `async` |
| `Flow<T>` | object, `T` is lost | `AsyncSequence` | `AsyncSequence` |
| sealed type | classes | `onEnum(of:)` | enum |
| `enum class` | class | Swift enum | enum |
| default arguments | lost | optional feature | lost |
| exception with `@Throws` | `throws` | `throws` | `throws` |
| exception without it | **the app stops** | **the app stops** | see the current docs |
| `companion object` | `Type.companion` | `Type.companion` | `Type.Companion.shared` |

## Memory

- In a closure that you give to Kotlin: `[weak self]`.
- Cancel subscriptions in `onDisappear`, or use `.task { }`, which cancels by itself.
- A circle across the border is never freed by either side.
