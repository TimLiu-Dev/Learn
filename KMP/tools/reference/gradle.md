title: Gradle and versions
---
## Versions this course uses

Checked in December 2026. The files in `projects/*/gradle/libs.versions.toml` are the truth.

| Tool | Version | Note |
|---|---|---|
| Kotlin | 2.4.21 | 2.5.0 is out. SKIE listed support up to 2.4.21 when this was written |
| Android Gradle Plugin | 9.5.3 | the KMP module and the app must be separate modules |
| Gradle | 9.8.0 | through the wrapper |
| Compose Multiplatform | 1.13.0 | needs `compileSdk` 37.1 or higher |
| Room | 3.0.3 | package `androidx.room3` |
| Ktor | 3.6.3 | |
| Navigation 3 | 1.2.0 | |
| Koin | 4.2.2 | |

## Commands

| I want to | Command |
|---|---|
| run shared tests quickly | `./gradlew :shared:jvmTest` |
| run one test class | `./gradlew :shared:jvmTest --tests "*M1*"` |
| check that iPhone code compiles | `./gradlew :shared:compileKotlinIosSimulatorArm64` |
| test on the iPhone simulator | `./gradlew :shared:iosSimulatorArm64Test` |
| build the Android app | `./gradlew :androidApp:assembleDebug` |
| find out why a library is there | `./gradlew :shared:dependencyInsight --configuration jvmCompileClasspath --dependency ktor` |
| see what is slow | add `--profile` |
| check the public API | `./gradlew checkKotlinAbi` |

## A shared module

:::file 1-junior-tally/shared/build.gradle.kts | kotlin { | }

## When it fails

| You see | It usually means |
|---|---|
| `No matching variant of ...` | the library has no build for one of your targets |
| `Unresolved reference` in one target only | the import exists on one platform and is used in common code |
| `Incompatible ABI version` for a klib | the library was built with a newer Kotlin than yours. Use an older version of it |
| `Expected ... has no actual declaration` | one target lacks its `actual` |
| Plugin is not compatible with AGP 9 | app and shared code are still in one module |
| `embedAndSign...` fails in a terminal | normal: only Xcode can run it |
| `commonTest ... host tests are not enabled` | harmless here: the tests run on the JVM target |
| `Unable to strip` native libraries | harmless in a debug build |
