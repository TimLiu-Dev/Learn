# Master plan for 2027

Three levels, three apps. Each level ends with something you can show.

| | Lessons | Project | You prove that you can |
|---|---|---|---|
| **Junior** | 1 to 15 | Tally | build one app for two phones and understand it |
| **Mid** | 16 to 35 | FieldNotes | own a feature from the database to the store |
| **Senior** | 36 to 47 | PulseSync | decide, migrate, release safely and explain why |

## The year

The dates assume about six hours a week. They are estimates, so change them after the first month, when you know your own speed.

| When | Study | At work or in public |
|---|---|---|
| January, February | lessons 1 to 15, Tally | tell your lead that you are learning KMP |
| March to May | lessons 16 to 35, FieldNotes | review one pull request a week |
| June | release FieldNotes, first interviews | ask real people to use it |
| July, August | a break from lessons: apply it | move one small rule of a real app into shared code |
| September, October | lessons 36 to 47, PulseSync | write a decision record for your team |
| November, December | mock interviews, fill the gaps | lead one change from idea to release |

Two things matter more than the dates: finish each project, and do real work from July on.

## One week

- **Three evenings:** one lesson each. Read, answer the quizzes, do the drill or the steps.
- **One longer session:** the project.
- **Every time you sit down:** five minutes on the [review page](review.html) first. It brings questions back after 1, 3, 7, 21 and 60 days.
- **Once a week:** press *Copy my progress* on the start page and paste it to your teacher, with one thing that was hard.

## One lesson

1. Read it once, without the keyboard.
2. Answer the quizzes. Read why the wrong options are wrong, too.
3. Do the drill with real tests. Hints are free. The solution is for afterwards.
4. Use it in the project on the same day if you can.
5. A week later, do the drill again from an empty file.

## Do you need all of it?

You already write Android apps, so test yourself first. If you can answer both quizzes and pass the drill without help, mark the lesson as done and go on. Lessons 7, 8, 13 and 14 may be familiar. **Do not skip 3 and 4** (Xcode and Swift), as they are where Android developers struggle.

## When may I move on?

| From | To | Only when |
|---|---|---|
| Junior | Mid | Tally runs on both phones, and you can answer the questions in lesson 15 aloud |
| Mid | Senior | someone else used FieldNotes for a day, and you can draw its sync on paper |
| Senior | interviews | another person ran PulseSync, questioned your design, and you changed something |

## The lessons

**Junior**

- *Tools:* 1 project shape, 2 Gradle, 3 Xcode, 4 Swift
- *Shared logic:* 5 what to share, 6 platform APIs, 7 coroutines, 8 state and ViewModels
- *Shared UI:* 9 Compose on iPhone, 10 themes, sizes and accessibility, 11 text and images, 12 navigation
- *Foundations:* 13 DataStore, 14 testing, 15 **Tally**

**Mid**

- *Network:* 16 Ktor, 17 JSON, 18 failures and tokens, 19 live updates
- *Data:* 20 Room, 21 migrations, 22 offline first, 23 secrets, 24 background work
- *Quality:* 25 dependency injection, 26 testing flows, 27 fakes, 28 UI tests
- *iPhone:* 29 Kotlin and Swift, 30 SwiftUI, 31 mixing native and Compose, 32 permissions and push
- *Shipping:* 33 CI, 34 release, 35 **FieldNotes**

**Senior**

- *Structure:* 36 modules, 37 build speed, 38 API design, 39 migration
- *Running it:* 40 memory and speed, 41 crashes, 42 security, 43 rollouts
- *Leading:* 44 system design, 45 reviews and decisions, 46 interviews, 47 **PulseSync**

## Your other courses

This plan does not repeat them. Lessons link to the right page when you need one.

- **Android:** coroutines, Flow, Room, WorkManager, system design
- **iOS:** Swift, memory, SwiftUI, Keychain, universal links

## How this course is made

Lessons are text files in `tools/lessons`. `python3 tools/build.py` turns them into pages. Code in the lessons comes from the projects, which compile and have tests. To correct a lesson, change the text file and build again.
