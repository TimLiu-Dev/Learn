title: The shape of a KMP project
win: open any modern KMP project and say what each folder is for.
minutes: 25
read: The basics of KMP project structure | https://kotlinlang.org/docs/multiplatform/multiplatform-discover-project.html
also: [Migrating to AGP 9](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html), because most tutorials still show the old layout
also: [Gradle cheat sheet](R:gradle)
---
You already know one kind of Kotlin project: Android code goes in, an APK comes out. A Kotlin Multiplatform (KMP) project compiles **the same Kotlin source several times**, once per *target*. For Android it becomes JVM bytecode. For iPhone it becomes a native framework that Xcode links like any other.

## Three parts

```text
projects/1-junior-tally
├── shared/        Kotlin for both phones: logic, storage, UI
├── androidApp/    an Android app: one Activity, a manifest
└── iosApp/        an Xcode project: a few lines of Swift
```

The two apps are thin shells. Each one starts, then hands over to `shared`.

Before Android Gradle Plugin (AGP) 9, one module often held both the shared code and the Android app. **AGP 9 does not allow that**: a module cannot be multiplatform and an Android application at once. If a tutorial shows `androidTarget()` or a `composeApp` module with `com.android.application` inside, it is showing the old layout.

## Source sets decide who sees what

Inside `shared/src` each folder is a *source set*.

| Folder | Compiled for | Can use |
|---|---|---|
| `commonMain` | every target | Kotlin and multiplatform libraries only |
| `androidMain` | Android | everything in common, plus the Android SDK |
| `iosMain` | iPhone and simulator | everything in common, plus Apple's frameworks |
| `commonTest` | every target with tests switched on | the test library |

The arrows point one way. `iosMain` can call `commonMain`; `commonMain` can never call `iosMain`. That is why `import android.content.Context` in `commonMain` fails to compile, and why that error is good news: it stops you before an iPhone user finds it.

## Targets are declared, not guessed

:::file 1-junior-tally/shared/build.gradle.kts | kotlin { | iosSimulatorArm64()).forEach

`iosArm64` is a real iPhone. `iosSimulatorArm64` is the simulator on an Apple silicon Mac. They share a processor type but not a system, so they are separate targets. The `jvm()` target ships nothing here. It lets tests run in seconds with no phone.

:::gaps declare the targets for a real iPhone and for the simulator
A shared module needs both before you can run on your desk and on your phone.
```kotlin
kotlin {
    android { /* namespace, SDK versions */ }
    listOf([[iosArm64()]], [[iosSimulatorArm64()]]).forEach {
        it.binaries.[[framework]] { baseName = "Shared" }
    }
    sourceSets {
        [[commonMain]].dependencies { implementation(libs.coroutines.core) }
    }
}
```
hint: Both names start with `ios`. Write the real iPhone first, then the one that says "simulator".
hint: Xcode links a framework. The source set seen by every target starts with "common".
why: Each target is a separate compilation. The dependency goes in `commonMain`, and Gradle picks the right build of coroutines for each target.
:::

:::quiz Shared code needs the battery level, which only Android and iOS system APIs know. Which source sets in `shared` can hold that code?
- In `commonMain`, with an if check per system | Common code cannot even name `BatteryManager` or `UIDevice`. The compiler stops you before any check runs.
* In `androidMain` and `iosMain`, one version each | Right. Each folder sees its own platform. Lesson 6 shows how common code calls them.
- In `commonTest`, because it is compiled for both | That folder holds tests. App code cannot use it.
:::

:::quiz A tutorial puts `com.android.application` and the multiplatform plugin in one module. What do you do in 2027?
- Copy it, since both plugins are still supported | Both plugins exist, but AGP 9 refuses the combination in one module.
- Replace the plugin with `com.android.library` | That one is refused as well. The multiplatform module has its own Android library plugin.
* Split it: a shared module plus an Android app | Right. The shared module uses `com.android.kotlin.multiplatform.library`, and the app depends on it.
:::

:::steps Do it now
- Open `projects/1-junior-tally` in Android Studio and let it sync.
- Find all three parts, then find each source set inside `shared/src`.
- Run the `androidApp` configuration on an emulator. You should see "The app runs!"
- Type `import android.content.Context` in any `commonMain` file, read the error, and undo it.
:::
