# Projects

| Folder | Level | What it is | Shared |
|---|---|---|---|
| [`0-drills`](0-drills/README.md) | all | 17 small exercises with tests | logic |
| [`1-junior-tally`](1-junior-tally/README.md) | junior | habit counter | logic and UI |
| [`2-mid-fieldnotes`](2-mid-fieldnotes/README.md) | mid | offline-first notes with sync | logic and UI |
| [`3-senior-pulsesync`](3-senior-pulsesync/README.md) | senior | live incidents, SDK, migration | logic only, native UI |

## How they work

Each folder is its own Gradle project. Open **that folder** in Android Studio, not this one.

```text
src/milestones   your work: files that compile but do nothing yet
src/solutions    a reference, used only when you add -Psolutions
src/commonTest   the tests: they tell you when a milestone is done
```

```bash
./gradlew :shared:jvmTest --tests "*M1*"              # check your work
./gradlew :shared:jvmTest --tests "*M1*" -Psolutions  # see the reference pass
```

The apps start from the first minute, so you can see your progress on a phone.

To keep your own history, copy a project out of this folder and run `git init` there.
