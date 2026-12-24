title: Offline first: save now, sync later
win: let people work without a connection and merge what two devices changed.
minutes: 60
read: Build an offline-first app | https://developer.android.com/topic/architecture/data-layer/offline-first
also: [Offline-first repository](../../Android/lessons/0040-offline-first-repository-ssot.html) in your Android course
also: [Local-first software](https://www.inkandswitch.com/essay/local-first/), for where this can lead
---
This is the most valuable lesson of the mid level. It comes up in interviews, and it is where shared code pays off most: sync rules must be the same on both phones.

## The database is the truth

```text
screen  <-- Flow --  Room  <-- pull --  server
screen  -- edit -->  Room  -- push -->  server
```

The screen reads only from the database. An edit is written there first and shows at once. The network catches up later. There is no "loading" state for data you already have.

## Remember what is not sent yet

Each note stores a few facts besides its text:

| Column | Question it answers |
|---|---|
| `dirty` | Does the server lack something? |
| `version` | Which server version did my edit start from? |
| `baseJson` | What did the note look like then? |
| `sentJson` | What did I send without getting an answer yet? |
| `deleted` | Must the server still be told about a delete? |

A delete is only marked. If you removed the row, nobody would remember to tell the server, and the note would come back with the next pull. That is true even for a brand new note: its first upload may be on the way right now.

## Conflicts

You change the title on the phone. A colleague ticks the same note as done. The server receives your edit "based on version 5" while it is at version 6 and answers **409 Conflict**.

"Last write wins" throws one of the edits away without telling anyone. A *three-way merge* compares both with the version they started from:

| | base | yours | theirs | result |
|---|---|---|---|---|
| title | Pump | **Pump 7** | Pump | Pump 7 |
| done | no | no | **yes** | yes |

Only one side changed each field, so both edits survive. If both changed the same text, one must lose. Choose a rule, and **keep the losing text where the user can see it**.

## The upload race

The phone sends "First". While it waits, the user types "Second". The server says OK. If you now clear `dirty`, "Second" is never sent. So compare the note with **what you sent** before clearing it:

:::file 2-mid-fieldnotes/shared/src/solutions/kotlin/dev/fieldnotes/sync/M3SyncEngine.kt | private suspend fun accept | }

## The lost answer

The phone sends "One". The server saves it, but the train enters a tunnel and the answer never arrives. The user goes on to "One two". If you now send that, the server says 409, and the app reports a conflict with "someone else". That someone is you.

So store each change **before** you send it. If no answer came, send exactly the same change again first. If the server's note equals what you sent, it had arrived the first time. Only then send the newer text.

:::file 2-mid-fieldnotes/shared/src/solutions/kotlin/dev/fieldnotes/sync/M3SyncEngine.kt | private suspend fun nextChange | }

:::drill Write the three-way merge. It is a small function, and it decides whether people trust your app.
hint: Write one helper for a single field: `pick(base, local, remote)`.
hint: If local equals base, or local equals remote, take remote. If remote equals base, take local.
hint: Otherwise it is a conflict: take remote and add the field's name to the list.
why: Merging field by field, not note by note, makes real conflicts rare. The list of conflicts lets the UI show what was lost.
:::

:::quiz Why keep the original version (`base`) and not only yours and theirs?
* Without it you cannot tell who changed what | Right. "Pump" and "Pump 7" differ, but only the base shows which one is the edit.
- The server asks for it with every single request | The server only needs the version number.
- It lets the user undo any change they have made | A nice side effect at most. Merging is the reason.
:::

:::quiz A user deletes a note offline. Why keep the row, marked as deleted?
- Removing rows from SQLite is slow on a phone | It is fast. The problem is forgetting, not speed.
* The server must be told, or it will come back | Right. The mark is the reminder. Remove the row once the server confirms.
- Room does not allow deletes while it is offline | Room knows nothing about your connection.
:::

:::steps Do it now
- Start milestone 3 of [FieldNotes](P:2-mid-fieldnotes/README.md), the sync engine. Take a few evenings for it.
- Draw the upload race on paper with two timelines before you write any code.
:::
