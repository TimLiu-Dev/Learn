# PulseSync: the senior project

Live incidents for people on call. Shared logic, with Jetpack Compose on Android and SwiftUI on iPhone.

```text
androidApp ─┬─> pulse-sdk ──> feature:incidents ──> core:realtime ──> core:model
            └─> core:rollout
iosApp ─────────> pulse-sdk
```

| Module | Job |
|---|---|
| `core:model` | plain data |
| `core:realtime` | the connection, gaps, reconnecting |
| `core:rollout` | flags, and old code next to new code |
| `feature:incidents` | what a person on call can do |
| `pulse-sdk` | the only door for the apps, and the only iOS framework |
| `build-logic` | one place for targets and settings |

## Run it

- **Android:** open this folder in Android Studio and run `androidApp`. The three chips stand for a remote flag.
- **iPhone:** open `iosApp/iosApp.xcodeproj` in Xcode and press Run.

A pretend server inside the app drops the connection every 30 seconds.

## Part 1: milestones with tests

Each module has its own `src/milestones`.

| | What | Lessons | Check |
|---|---|---|---|
| 1 | a feed you can trust | 19, 43 | `./gradlew :core:realtime:jvmTest --tests "*M1*"` |
| 2 | optimistic actions | 22, 36 | `./gradlew :feature:incidents:jvmTest --tests "*M2*"` |
| 3 | migration and rollout | 39, 43 | `./gradlew :core:rollout:jvmTest --tests "*M3*"` |
| 4 | an API for Swift | 38 | `./gradlew :pulse-sdk:jvmTest --tests "*M4*"` |

`./gradlew jvmTest -Psolutions` runs the reference for all of them.

To run the reference on an iPhone, or from the Run button, add the line `solutions=true` to `gradle.properties`. Remove it before you go back to your own code.

### The public API check

The three modules that Swift sees each hold their public API as text, in `api/`.

```bash
./gradlew checkKotlinAbi    # does the code still match?
./gradlew updateKotlinAbi   # yes, this change was intended
```

Add a parameter to `acknowledge`, run the check, and read what it says.

### Find the planted bug

The old Android code has a mistake that users have seen for years. Once milestones 1 to 4 are done, choose `shadow` in the app and read the report at the bottom.

## Part 2: lead

Write these in `docs/`. One ADR is there as an example.

- `design.md`: goals, limits with numbers, two rejected options
- `adr/`: at least three decisions, with what they cost
- `performance.md`: what you measured, how, before and after
- `rollout.md`: stages, signals, limits for stopping
- `postmortem.md`: one incident that you caused on purpose

## Known limits

- The apps use the pretend server. `WebSocketTransport` is the real one and has a test against a real socket.
- Dependencies between modules are kept by review only. A check for "features never depend on features" is a good exercise.
