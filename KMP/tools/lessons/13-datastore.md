title: Keep small data with DataStore
win: save data that survives a restart, and never corrupt it with two writers.
minutes: 30
read: Set up DataStore for KMP | https://developer.android.com/kotlin/multiplatform/datastore
also: [DataStore](../../Android/lessons/0039-jetpack-datastore-proto-vs-preferences.html) in your Android course
---
DataStore replaces `SharedPreferences`, and it is multiplatform. It is right for settings and short lists. When you need to search, sort or join, use Room ([lesson 20](L20)).

| Data | Where |
|---|---|
| Theme, last tab, small lists | DataStore |
| Notes, messages, anything you query | Room |
| Tokens, passwords | Keystore and Keychain, [lesson 23](L23) |
| Photos, PDFs | files |

## One file, one instance

:::file 1-junior-tally/shared/src/commonMain/kotlin/dev/tally/AppContainer.kt | class AppContainer | val habits

Only the **path** differs by platform. Android passes something inside `filesDir`, and iOS passes the documents folder. Creating two DataStores for the same file throws an `IllegalStateException`, so create it once, where the app starts.

## Read as a flow, write as a transaction

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/M2DataStoreHabitRepository.kt | private suspend fun change | }

`edit` runs one at a time. Inside the block you see the latest data, so read, change and write **inside it**. This version looks fine and loses data:

```kotlin
val current = habits.first()        // read
store.edit { it[key] = encode(current + new) }   // someone may have written in between
```

## Expect bad data

Two things can be bad: the text you stored, or the whole file. Reading must not crash the app at start, because the user could never open it to fix anything.

:::file 1-junior-tally/shared/src/solutions/kotlin/dev/tally/M2DataStoreHabitRepository.kt | private fun Preferences.read() | }

An empty list is a decision, and here it is acceptable. For data that people would miss, report the error and keep a copy of the damaged text.

:::gaps count app starts, correctly
```kotlin
private val launches = [[intPreferencesKey]]("launches")

val launchCount: Flow<Int> = store.[[data]].map { it[launches] ?: 0 }

suspend fun recordLaunch() {
    store.[[edit]] { prefs ->
        prefs[launches] = ([[prefs[launches]]] ?: 0) + 1
    }
}
```
hint: The key function is named after the type it stores.
hint: Read the old value from the block's own parameter, not from the flow.
why: Reading `prefs[launches]` inside `edit` sees the latest value, and no other write can happen between the read and the write.
:::

:::quiz Two screens each create a DataStore for the same file. What happens?
- They share the file, and the last write wins | DataStore guards against this, because silent loss is worse than a crash.
* It throws, since one file allows one instance | Right. Create it once and pass it to whoever needs it.
- Each gets a private copy until the app closes | There is no copy. Both would point at the same file.
:::

:::quiz Where should a login token be stored?
- In DataStore, since the app folder is private | Private is not encrypted. Backups and rooted phones can expose it.
- In a constant, since the source is compiled | Anyone can read strings out of an app. It also cannot change per user.
* In encrypted storage backed by the system | Right. Keystore and Keychain exist for this. Lesson 23 builds both.
:::

:::steps Do it now
- Do milestone 2 of [Tally](P:1-junior-tally/README.md). The four tests cover restart and damaged data.
- Do milestone 3, the ViewModel, with what you learned in [lesson 8](L8).
- Run the app. Turn on TalkBack or VoiceOver and add a habit without looking at the screen.
:::
