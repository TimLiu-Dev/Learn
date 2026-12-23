title: Make the build fast
win: measure a slow KMP build and fix the thing that is really slow.
minutes: 30
read: Improving Kotlin/Native compilation time | https://kotlinlang.org/docs/native-improving-compilation-time.html
also: [Configuration cache](https://docs.gradle.org/current/userguide/configuration_cache.html)
also: [Gradle cheat sheet](R:gradle)
---
Six developers who wait two extra minutes thirty times a day lose six hours daily. Few things a senior does have such a clear value. But **measure first**. Most advice on the internet fixes builds that you do not have.

## Measure

```bash
./gradlew :shared:jvmTest --profile     # report in build/reports/profile
./gradlew :shared:jvmTest --scan        # more detail, but it uploads build data to Gradle
```

Ask your company before you use `--scan`. Then look at three different situations, as they have different causes:

| Situation | Usual cause |
|---|---|
| nothing changed, still slow | configuration, or a task that is never up to date |
| one line changed | modules too large, too many targets built |
| clean build in CI | no caches, or everything runs in one job |

## What usually helps in KMP

1. **Build only the target you need.** `assemble` and `build` compile every target, in debug and release. `:shared:jvmTest` or `:shared:compileKotlinIosSimulatorArm64` is enough while you work.
2. **Never link a release framework by habit.** `linkRelease...` optimises the whole program and takes many times longer than debug.
3. **Leave the Native cache alone.** `kotlin.native.cacheKind=none` appears in old forum answers. It makes every debug link slow. If you find it, remove it and test.
4. **Turn on Gradle's caches:**

:::file 3-senior-pulsesync/gradle.properties

5. **Reduce what recompiles.** Changing a public function recompiles every module that uses it. Small public APIs make builds faster as well as cleaner.

:::warn More memory is not always faster
The heap should be as large as the build needs. If you set 16 GB on a 16 GB laptop, the system swaps, and all of it gets slower.
:::

## Keep it fast

Write down two numbers, the time after a one-line change and the CI time, and look at them each month. Builds get slower by a few seconds a week, and nobody notices until it is minutes.

:::gaps choose the smallest task that answers the question
```bash
# Is my shared logic right?
./gradlew :shared:[[jvmTest]]

# Does it still compile for the iPhone simulator?
./gradlew :shared:[[compileKotlinIosSimulatorArm64]]

# Why is this so slow? (keep the report on this machine)
./gradlew :shared:jvmTest --[[profile]]
```
hint: The fastest target has no phone in it.
hint: The last one writes an HTML report into `build/reports`.
hint: A compile task is called `compileKotlin` plus the target name.
why: Compiling for iOS skips linking, which is the slow part. You learn whether the code is valid in seconds, without a framework.
:::

:::quiz A build with no changes takes 40 seconds. Where do you look?
* In the profile, for tasks that run every time | Right. With no changes, nearly all tasks should be up to date. One that writes a timestamp is a typical culprit.
- In the source code, for very large Kotlin files | They matter when code is compiled. Nothing should compile here.
- In the settings, to double the heap for Gradle | Perhaps, but you do not yet know that memory is the limit.
:::

:::quiz Which change most often makes daily iOS work faster?
- Upgrade every library to its very latest version | It may help or hurt. It is not a plan.
- Move all of the shared code into a single module | Then each change recompiles everything.
* Link debug for one target, and never release | Right. Release linking for two targets is the most common waste.
:::

:::steps Do it now
- Profile PulseSync twice in a row without changes. Which tasks still run?
- Change a private function in `core:model`, then a public one, and compare what recompiles.
:::
