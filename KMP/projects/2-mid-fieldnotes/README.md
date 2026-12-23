# FieldNotes: the mid-level project

Notes for people who work without a signal. Write offline, sync later, lose nothing.

Compose Multiplatform · Room 3 · Ktor with token refresh · Koin · WorkManager and BGTaskScheduler · Keystore and Keychain

```text
screen  <-- Flow --  Room  <-- pull --  server
screen  -- edit -->  Room  -- push -->  server
```

## Run it

- **Android:** open this folder in Android Studio and run `androidApp`.
- **iPhone:** open `iosApp/iosApp.xcodeproj` in Xcode and press Run.

There is no server to install. `DemoServer.kt` lives inside the app and speaks real HTTP. It forgets everything when the app restarts, and the sync engine copes with that.

## Milestones

Your files are in `shared/src/milestones`.

| | What | Lessons | Check |
|---|---|---|---|
| 1 | Ktor client, refresh, errors | 16 to 18 | `./gradlew :shared:jvmTest --tests "*M1*"` |
| 2 | repository and migration | 20, 21 | `./gradlew :shared:jvmTest --tests "*M2*"` |
| 3 | sync engine | 22, 24 | `./gradlew :shared:jvmTest --tests "*M3*"` |
| 4 | ViewModels | 8, 26 | `./gradlew :shared:jvmTest --tests "*M4*"` |
| 5 | one native SwiftUI screen | 29, 30 | you decide and explain |
| 6 | CI, release, a real tester | 33, 34 | `ci/build.yml` is green |

The milestones do not depend on each other's code, so you can change the order.

### Milestone 5 in more detail

Show the list of notes in SwiftUI, as a second tab next to the Compose one. Choose one way and write down why:

- **SKIE:** add `alias(libs.plugins.skie)` to `shared/build.gradle.kts`. The version is already in the catalog. Check first that it supports the Kotlin version here.
- **Your own bridge:** use the class from the lesson 38 drill.

Your own bridge has no reference solution here. Compare it with `3-senior-pulsesync/iosApp`.

## Rules of the sync

- Fields are merged one by one against the last common version.
- If both sides changed the same text, the server's wins and yours is shown to the user.
- An edit beats a delete.
- One refused note does not stop the others.

## Known limits

- Strings are in the code. Move them to resources, as in Tally.
- Deleted notes stay on the server for ever.
- There is no login screen, only a button.
