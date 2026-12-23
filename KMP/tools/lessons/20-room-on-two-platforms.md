title: Room on two platforms
win: set up one database for both phones and know when to pick SQLDelight.
minutes: 40
read: Set up Room for KMP | https://developer.android.com/kotlin/multiplatform/room
also: [Room](../../Android/lessons/0037-room-database-ksp-entities-relations.html) in your Android course
also: [SQLite for KMP](https://developer.android.com/kotlin/multiplatform/sqlite)
also: [SQLDelight](https://sqldelight.github.io/sqldelight/latest/)
---
Room 3 is multiplatform. Entities, DAOs and queries look as they do on Android, with a new package: `androidx.room3`. Three things are new.

## 1. KSP runs once per target

Room generates code for each target, so each one needs the compiler:

:::file 2-mid-fieldnotes/shared/build.gradle.kts | dependencies { | }

:::file 2-mid-fieldnotes/shared/build.gradle.kts | listOf("kspAndroid" | }

Forget one line, and only that target fails. On Android and the JVM it even compiles, and then crashes when the database is opened: `Cannot find implementation for ... AppDatabase`.

## 2. iOS needs help to find the database class

:::file 2-mid-fieldnotes/shared/src/commonMain/kotlin/dev/fieldnotes/local/AppDatabase.kt | @Database( | override fun initialize

Android finds the generated class by reflection. iOS has none, so `@ConstructedBy` names an object that Room fills in. You declare it and never write its `actual`.

## 3. You choose the SQLite driver

`BundledSQLiteDriver` puts the same SQLite version in both apps. Android phones otherwise carry whatever version their maker shipped, so a query could work on your phone and fail on an older one. It is what Google recommends, and it adds about a megabyte.

Only the file path differs by platform, as with DataStore.

## Write with `@Upsert`

`@Insert(onConflict = REPLACE)` **deletes** the old row and inserts a new one. With a foreign key and `ON DELETE CASCADE`, saving a note would delete its photos. `@Upsert` updates the row in place.

## Room or SQLDelight?

| | Room 3 | SQLDelight |
|---|---|---|
| You write | Kotlin with SQL in annotations | `.sq` files, Kotlin is generated |
| Feels natural if | you know Room | you like SQL and code review of SQL |
| Migrations | automatic for simple changes, or Kotlin | `.sqm` files in SQL |
| Choose it for | teams coming from Android | teams that already use it |

Both are good. At work you will use whichever is there already. This course uses Room because you know it.

:::gaps a DAO that shares well
```kotlin
[[@Dao]]
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY title")
    fun observeAll(): [[Flow]]<List<NoteEntity>>

    @[[Upsert]]
    [[suspend]] fun put(note: NoteEntity)
}
```
hint: A query that keeps emitting returns a stream. A single write takes time and returns once.
hint: Do not use the annotation that deletes the row first.
why: Room 3 has no blocking DAO functions on any platform. Each one is `suspend` or returns a stream such as `Flow`. Room 2 still allowed blocking ones on Android.
:::

:::quiz Saving a note with `REPLACE` makes its photos disappear. Why?
* REPLACE deletes the row, and photos cascade | Right. The foreign key does its job when the old row goes. Use `@Upsert`.
- The photo table was never added to the database | Then the app would not compile or start.
- Room clears related tables on every new write | Room never does that. SQLite followed the cascade rule you wrote.
:::

:::quiz Why use the bundled SQLite driver on both phones?
- It is the only driver that runs on an iPhone | iOS also has a driver that uses the system's SQLite.
- It encrypts the database file without any code | It does not encrypt. That needs another library.
* Both apps then have the same SQLite version | Right. A query you tested behaves the same on every phone.
:::

:::steps Do it now
- Read `AppDatabase.kt` in FieldNotes. For each column of `NoteEntity`, say which problem it solves.
- Start milestone 2 of [FieldNotes](P:2-mid-fieldnotes/README.md): the repository.
:::
