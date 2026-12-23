title: Mix Compose and native screens
win: put a Compose screen in an iOS app and a native map in a Compose screen.
minutes: 30
read: Integration with the UIKit framework | https://kotlinlang.org/docs/multiplatform/compose-uikit-integration.html
also: [Integration with SwiftUI](https://kotlinlang.org/docs/multiplatform/compose-swiftui-integration.html)
also: [UIKit interoperability](../../IOS/lessons/0039-uikit-interoperability.html) in your iOS course
---
Few companies start with an empty project. You bring one shared screen into a five-year-old app, or you need one native control inside shared UI. Both directions work.

## Compose inside an iOS app

Expose **one screen**, not the whole app. Pass in what it needs and let the iOS side handle leaving:

```kotlin
fun NoteEditorViewController(noteId: String, onClose: () -> Unit): UIViewController =
    ComposeUIViewController { NoteEditor(noteId, onClose) }
```

The iOS app pushes it like any other controller. Its navigation stays in charge, so the swipe back and the title behave as users expect. Avoid two navigation systems on the same screen.

## A native view inside Compose

A map, a video player, a web page, an ad: take the platform's own. Common code declares the need, and each platform fills it.

```kotlin
// commonMain
@Composable expect fun SiteMap(latitude: Double, longitude: Double, modifier: Modifier = Modifier)
```

```kotlin iosMain
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun SiteMap(latitude: Double, longitude: Double, modifier: Modifier) {
    UIKitView(
        factory = { MKMapView() },
        modifier = modifier,
        update = { map ->
            val centre = CLLocationCoordinate2DMake(latitude, longitude)
            map.setRegion(MKCoordinateRegionMakeWithDistance(centre, 1_000.0, 1_000.0), animated = false)
        },
    )
}
```

`factory` runs once. `update` runs when the state it reads has changed. Create the view in `factory` and only set values in `update`. If you create listeners in `update`, you add a new one each time.

Import `UIKitView` from `androidx.compose.ui.viewinterop`. Older articles show another package.

## Know the limits

- Give maps, videos and web pages a size, because they have no natural one. Since Compose Multiplatform 1.10, simple views such as a label can use their own size, but not views that depend on Auto Layout.
- Touches: a map in a scrolling column has to share the drag with the list. Try it on a phone early.
- Each native view costs more than a composable. One map is fine. Fifty in a list are not.

:::gaps show a native progress ring in Compose
```kotlin
UIKitView(
    [[factory]] = { UIActivityIndicatorView() },
    modifier = Modifier.[[size]](40.dp),
    [[update]] = { view ->
        if (isLoading) view.startAnimating() else view.stopAnimating()
    },
)
```
hint: One of the lambdas runs once and the other after every change.
hint: The second gap is a modifier that sets a fixed width and height.
why: `isLoading` is read inside `update`, so a change to it runs `update` again. The view itself is created only once.
:::

:::quiz A click listener is added in `update`. What do users notice?
- Nothing, because `update` runs a single time | `factory` runs once. `update` runs again after changes.
* One tap starts the action several times | Right. Each update adds another listener. Add it in `factory`.
- The view disappears after its second update | The view stays. The listeners pile up.
:::

:::quiz You add one shared screen to a large iOS app. Who should own the navigation?
* The iOS app, which pushes the screen itself | Right. One owner means that Back, titles and gestures stay consistent.
- The Compose screen, with its own back stack | Then the swipe back leaves the whole feature, not one step.
- Both, and they inform each other of changes | Keeping two stacks in step is a steady source of bugs.
:::
