title: Project: ship FieldNotes
win: own a feature from the database to the store and defend how you built it.
minutes: 1500
read: Build an offline-first app | https://developer.android.com/topic/architecture/data-layer/offline-first
also: [FieldNotes: milestones and commands](P:2-mid-fieldnotes/README.md)
also: [Now in Android](https://github.com/android/nowinandroid), a well-explained reference app from Google
---
FieldNotes is a notebook for people who work where there is no signal. It is the project to show for mid-level jobs, because it contains the problems that real apps have.

## What you build

| Milestone | Lessons | Done when |
|---|---|---|
| 1. Network and login | 16 to 18 | `--tests "*M1*"` passes |
| 2. Database and migration | 20, 21 | `--tests "*M2*"` passes |
| 3. Sync engine | 22, 24 | `--tests "*M3*"` passes |
| 4. ViewModels | 8, 26 | `--tests "*M4*"` passes |
| 5. One native screen | 29, 30 | the list exists in SwiftUI, next to the Compose one |
| 6. Pipeline and release | 33, 34 | CI is green, and someone else has it on their phone |

The demo server lives inside the app, so you need no backend. Its rules are in `DemoServer.kt`, and it speaks real HTTP.

Milestones 5 and 6 have no tests here. Judging your own result is part of the mid level. Ask your teacher for a review of both.

## Try to break it

Do these by hand, on a phone, with the app you built:

:::steps Break it
- Airplane mode: create, edit and delete notes. Restart the phone. Go online. Is everything right?
- Edit the same note on two devices while both are offline. Then connect them one after the other.
- Type while an upload is running. Use a slow network setting.
- Let the login expire in the middle of a sync.
- Install version 1, add notes, then install your version 2 over it.
:::

:::quiz In the interview you are asked: "What happens if two people edit the same note?" What is the strongest answer?
- "We use Room and Ktor, so it is all handled" | Libraries store and send. They do not decide which edit wins.
* "Fields are merged; lost text is kept and shown" | Right. You name the rule, the cost, and what the user sees.
- "The last write wins, as it is the simplest way" | It is honest, but be ready to say whose work disappears, and who finds out.
:::

:::quiz Which line belongs in your README and your CV?
- "Improved sync speed by 40% with clean design" | If you did not measure it, do not write it. One question reveals it.
- "Used Kotlin, Ktor, Room, Koin, Compose, SKIE" | A list of names does not show that you solved anything.
* "Offline edits merge by field; 44 tests cover it" | Right. It is specific and true, and anyone can open the repository and check.
:::

## Can you explain it?

:::recall Why does `accept()` compare the note with what was sent before it clears `dirty`?
The user may have typed while the upload was running. If the note no longer says what you sent, the server has the older text. The note stays dirty and goes out with the next sync.
:::

:::recall Why does a refresh that fails without a connection keep the tokens?
Only the server can say that a session is over. No answer means nobody knows, so signing out would punish people for being in a tunnel.
:::

:::recall Which part would you change first if the app had a million users, and why?
There is no single right answer. Good ones name a limit and a sign that you reached it. For example: pulls would become too large, so deleted notes need an end date on the server and the first sync needs paging you can resume.
:::

:::steps Before you call it finished
- The README has a diagram of the sync, the merge rule, and what you decided **not** to do.
- Another person installed it and used it for a day. You fixed at least one thing they found.
- You reviewed your own pull requests before merging them, in writing.
- You can draw the whole data flow on paper in five minutes.
:::
