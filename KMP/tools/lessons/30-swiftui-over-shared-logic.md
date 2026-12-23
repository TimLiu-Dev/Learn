title: A SwiftUI screen over shared logic
win: drive a native iPhone screen from Kotlin state, without leaks.
minutes: 40
read: Managing model data in your app | https://developer.apple.com/documentation/swiftui/managing-model-data-in-your-app
also: [Observation](../../IOS/lessons/0026-observation-framework.html) and [main actor](../../IOS/lessons/0016-global-actors-and-mainactor.html) in your iOS course
also: [Flows in SwiftUI with SKIE](https://skie.touchlab.co/features/flows-in-swiftui)
---
iOS teams often want real SwiftUI. Then Kotlin supplies state, and Swift draws it. The trick is a thin adapter between them, **the only Swift file that knows Kotlin is there**.

## The adapter

:::file 3-senior-pulsesync/iosApp/iosApp/iOSApp.swift | @MainActor @Observable | }

Read it for four decisions:

1. `@Observable` tells SwiftUI to redraw a view when `state` changes.
2. `@MainActor` keeps all of it on the main thread. The shared code promises to call back there, and `assumeIsolated` states that promise. If it were ever broken, the app would stop at once, not misbehave now and then.
3. `[weak self]` breaks the circle from [lesson 4](L4).
4. `start` and `stop` follow the screen. No screen, no subscription.

## The view knows nothing about Kotlin

```swift
struct IncidentsView: View {
    let model: IncidentsModel
    var body: some View {
        List(model.state.rows, id: \.incident.id) { row in
            Text(row.incident.title)
        }
    }
}
```

`id:` must be the real id. If it changes, SwiftUI thinks the row is new, and animations and scrolling jump.

## With SKIE, the subscription is shorter

```swift
.task {
    for await state in viewModel.state { self.state = state }
}
```

`.task` starts when the view appears and is cancelled when it goes. SKIE passes that on to the Kotlin flow, so there is nothing to clean up.

## Who owns a shared ViewModel?

Android's `ViewModelStore` calls `onCleared` for you. SwiftUI has no such thing. If you use a shared `ViewModel` in Swift, somebody has to clear it, or its `viewModelScope` never stops. That is one reason why PulseSync exposes a small client with `cancel()` and `close()` and keeps the `ViewModel` class on the Android side.

:::gaps an adapter that updates SwiftUI safely
```swift
@MainActor [[@Observable]]
final class NotesModel {
    private(set) var state: NotesState
    @ObservationIgnored private var subscription: Subscription?

    func start() {
        guard subscription == [[nil]] else { return }
        subscription = client.observe { [[[weak self]]] new in
            [[MainActor]].assumeIsolated { self?.state = new }
        }
    }
}
```
hint: SwiftUI must notice changes. The closure must not own the model.
hint: `onAppear` can run more than once, so protect against a second subscription.
why: The guard matters. Going to a detail screen and back calls `onAppear` again, and without it you would have two subscriptions and lose the first.
:::

:::quiz The list flickers and loses its scroll position at every update. What is the likely cause?
- SwiftUI cannot show data that comes from Kotlin | It can. It only sees Swift-visible objects.
- The updates arrive on the wrong dispatcher here | That gives a crash or a runtime warning, not jumping rows.
* Rows have no stable id, so all of them look new | Right. Use the incident's own id, not the index or a new UUID.
:::

:::quiz Why keep Kotlin types out of most SwiftUI views?
* One file changes when the shared API changes | Right. It also lets iOS developers preview views with simple data.
- SwiftUI views run faster with Swift-only types | There is a small cost to crossing the border, but design is the main reason.
- Apple rejects apps whose views use other types | Apple does not care which language made a class.
:::
