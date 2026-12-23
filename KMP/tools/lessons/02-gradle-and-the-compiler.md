title: Gradle and the compiler, without fear
win: add a library to a KMP project and read a build failure from the right end.
minutes: 25
read: Adding dependencies on multiplatform libraries | https://kotlinlang.org/docs/multiplatform/multiplatform-add-dependencies.html
also: [Compatibility and versions](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)
also: [Gradle cheat sheet](R:gradle)
---
Most KMP frustration in the first month is Gradle, not Kotlin. You need four ideas.

## 1. Versions live in one file

`gradle/libs.versions.toml` is the *version catalog*. Every module reads from it, so there is one place to look and one place to change.

```toml gradle/libs.versions.toml
[versions]
kotlin = "2.4.21"
ktor = "3.6.3"

[libraries]
ktor-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }

[plugins]
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
```

`ktor-core` in the file becomes `libs.ktor.core` in a build script. Dashes turn into dots.

## 2. A library must support all your targets

A dependency in `commonMain` must be published for **every** target you declared. If it is not, Gradle says something like *"No matching variant of ... was found"* and names the target, often `ios_simulator_arm64`. That is not a broken cache. The library simply has no iPhone version. Search [klibs.io](https://klibs.io) before you choose one.

## 3. Compiler plugins move with Kotlin

Compose, serialization and SKIE plug into the compiler. (SKIE makes Kotlin nicer to call from Swift, [lesson 29](L29).) The first two are released together with Kotlin. SKIE is not, so each release supports particular Kotlin versions. KSP, which generates code for Room, was tied to one Kotlin version too, but has been separate since 2.3.0. This course uses Kotlin **2.4.21** although 2.5.0 is out, because at the time of writing SKIE listed support up to 2.4.21. That is a normal decision at work: **the slowest plugin you need sets your Kotlin version**.

The same is true for ordinary libraries on iPhone. A native library built with a newer Kotlin cannot be read by an older compiler. Android still compiles, so you see `Unresolved reference` for iOS only. The real reason is a warning further up: *"KLIB loader: Incompatible ABI version 2.5.0"*. Use an older version of the library, or upgrade Kotlin.

## 4. Read failures from "What went wrong"

```text
e: file:///.../commonMain/kotlin/App.kt:12:37 Unresolved reference 'navigation3'.

* What went wrong:
Execution failed for task ':shared:compileKotlinJvm'.
> Kotlin compiler: UNRESOLVED_IMPORT
```

Look for lines that start with `e:` first. They name a file and line. The task name tells you which target failed: `compileKotlinIosSimulatorArm64` failing alone means the problem is iPhone-only. Ignore the stack trace until both of those have told you nothing.

:::gaps add Ktor for both phones
Common code gets the core. Each platform gets an *engine*, the part that really opens connections.
```kotlin
sourceSets {
    [[commonMain]].dependencies { implementation(libs.ktor.[[core]]) }
    androidMain.dependencies { implementation(libs.ktor.okhttp) }
    [[iosMain]].dependencies { implementation(libs.ktor.darwin) }
}
```
hint: The catalog name `ktor-core` becomes a dotted name.
hint: Darwin is the name of the system underneath iOS.
why: `ktor-client-core` is published for every target. OkHttp needs the JVM and the Darwin engine needs Apple's networking, so each goes in its platform source set.
:::

:::quiz Gradle reports no matching variant for `ios_simulator_arm64` on a library in `commonMain`. What is the likely cause?
* The library has no version for that target | Right. Check klibs.io, then pick another library or put it behind an interface on Android only.
- The Gradle cache is damaged and needs deleting | Deleting caches is slow and rarely helps. The message names a missing target, which is a fact about the library.
- Xcode is missing the simulator for that device | Gradle resolves libraries without looking at your simulators at all.
:::

:::quiz Kotlin 2.6 is released today. When should your team upgrade?
- Today, since older versions stop working fast | Kotlin supports previous versions for a while. Nothing breaks on release day.
- Only when Android Studio asks you to upgrade | The IDE does not know which compiler plugins your build depends on.
* Once every compiler plugin you use supports it | Right. Check SKIE first, then the requirements of KSP and Compose, and upgrade in a separate change.
:::

:::steps Do it now
- Open the catalog in `projects/1-junior-tally` and find how `libs.turbine` is declared.
- Run `./gradlew :shared:dependencies --configuration commonMainImplementation` and find coroutines.
- Misspell one import on purpose, build, and find the `e:` line. Then undo it.
:::
