# Tally: the junior project

Count how many days in a row you kept a habit. One shared module, one UI, two phones.

Kotlin 2.4 · Compose Multiplatform · Navigation 3 · DataStore · ViewModel

## Run it

- **Android:** open this folder in Android Studio and run `androidApp`.
- **iPhone:** open `iosApp/iosApp.xcodeproj` in Xcode, choose a simulator and press Run. A real phone also needs your team under *Signing & Capabilities*.

## Milestones

All your files are in `shared/src/milestones`.

| | File | Lessons | Check |
|---|---|---|---|
| 1 | `M1Streak.kt` | 5, 14 | `./gradlew :shared:jvmTest --tests "*M1*"` |
| 2 | `M2DataStoreHabitRepository.kt` | 13 | `./gradlew :shared:jvmTest --tests "*M2*"` |
| 3 | `M3HabitsViewModel.kt` | 7, 8 | `./gradlew :shared:jvmTest --tests "*M3*"` |
| 4 | `ui/M4HabitsScreen.kt` | 9 to 12 | `./gradlew :shared:jvmTest --tests "*M4*"` |
| 5 | your own feature | all | a test that you write first |

A few tests pass before you start, because "do nothing" is sometimes the right answer. A milestone is done when all of its tests pass.

`-Psolutions` builds the whole app with the reference. Try it once at the start, to see where you are going.

To run the reference on an iPhone, or from the Run button, add the line `solutions=true` to `gradle.properties`. Remove it before you go back to your own code.

## Known limits

- `today` is read when the data changes. If the app stays open past midnight, the list is old until the next change. Fixing that is a good milestone 5.
- Damaged data becomes an empty list. That is acceptable for a habit counter and not for a bank.
