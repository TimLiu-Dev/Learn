title: Split the code into modules
win: divide a growing codebase into modules and give iOS exactly one framework.
minutes: 40
read: Multi-module and umbrella frameworks | https://kotlinlang.org/docs/multiplatform/multiplatform-project-configuration.html
also: [Android modularization guide](https://developer.android.com/topic/modularization)
also: [Sharing build logic with convention plugins](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html)
---
One shared module is right for one team and a year of work. Beyond that you see the signs: every change rebuilds everything, and any class can call any other class.

## Split by reason to change

:::file 3-senior-pulsesync/settings.gradle.kts | include( | )

- `core:*` is used by many and knows nothing about features.
- `feature:*` is one thing a user can do. **Features never depend on each other.** If two need the same thing, it moves to `core`, or an interface connects them.
- `pulse-sdk` is the front door for the apps.

Do not split by layer (`:data`, `:domain`, `:ui`). Every feature would then touch every module, and you get the cost of modules without the benefit.

Modules are not free. Each one adds a build file and work for Gradle. Split when it hurts, not before. Ten modules for two people is a warning sign.

## One framework for iOS

Kotlin/Native frameworks each contain **their own copy** of the Kotlin runtime and of every shared class. Ship two, and `Incident` from one is a different type from `Incident` in the other. A singleton exists twice.

So one *umbrella* module gathers the rest and produces the only framework:

:::file 3-senior-pulsesync/pulse-sdk/build.gradle.kts | listOf(iosArm64() | }

`export` makes a dependency's classes appear in the Swift API under their own names. It takes **every** public class of that module, so hide the ones Swift does not need with `@HiddenFromObjC` ([lesson 29](L29)). Export only what Swift has to name. Everything exported is API you have to keep stable, and it makes the framework larger.

## Decide once, in a convention plugin

:::file 3-senior-pulsesync/build-logic/src/main/kotlin/pulse.kmp.gradle.kts | kotlin { | }

A module's build file now contains only what is special about it. Raising `minSdk` is one line for the whole project.

:::gaps an umbrella that exports the model and hides the network
```kotlin
it.binaries.framework {
    baseName = "PulseSdk"
    [[export]](project(":core:model"))
}

sourceSets {
    commonMain.dependencies {
        [[api]](project(":core:model"))
        [[implementation]](project(":core:realtime"))
    }
}
```
hint: What you export has to be a dependency that is visible to users of this module.
hint: One kind of dependency passes its types on, and the other keeps them inside.
why: `export` works only for `api` dependencies. The realtime module stays an `implementation` detail, so you can replace WebSockets without changing the iOS app.
:::

:::quiz Two teams each ship their own Kotlin framework in one iOS app. What breaks?
- Nothing, as each framework is independent | Independent is the problem: the same class exists twice as two different types.
* Shared types do not match, and state is doubled | Right. The app also carries two runtimes. One umbrella solves it.
- Xcode refuses to link more than one framework | It links them happily. The trouble starts while the app runs.
:::

:::quiz `feature:chat` needs something from `feature:profile`. What do you do?
- Add the dependency, as it is only a single class | That is how a web of features starts. Soon none can be built or changed alone.
- Copy the class, so that both features stay apart | Now each fix has to be made twice.
* Move that part to `core`, or use an interface | Right. Features stay independent, and the shared piece has a clear home.
:::

:::steps Do it now
- Open [PulseSync](P:3-senior-pulsesync/README.md) and draw its modules with arrows. Check that no arrow points from core to feature.
- Start milestone 1, the realtime feed.
:::
