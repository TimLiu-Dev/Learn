title: Change the database without losing notes
win: ship a new column and prove that old data survives.
minutes: 30
read: Migrate your Room database | https://developer.android.com/training/data-storage/room/migrating-db-versions
also: [Room migrations](../../Android/lessons/0038-reactive-room-queries-database-migrations.html) in your Android course
---
Your app is installed with version 1 of the database. Your update expects version 2. In between lies the only copy of someone's data.

## The rules

1. Any change to an entity needs a higher `version` and a way to get there.
2. **Never edit a migration that has shipped.** Phones that ran the old one will not run it again.
3. Users skip versions. Someone will go from 1 to 5 in one update. Room runs each step in order.
4. `fallbackToDestructiveMigration` deletes everything. It is fine for a cache you can download again, and nowhere else.

## Keep the schema history

:::file 2-mid-fieldnotes/shared/build.gradle.kts | room3 { | }

Every build writes a JSON file that describes the schema of that version. **Commit it.** Without version 1's file, you cannot check that a migration starts from what users really have. In review, it also shows a change to the database that nobody mentioned.

## A migration

:::file 2-mid-fieldnotes/shared/src/solutions/kotlin/dev/fieldnotes/local/M2RoomNotesRepository.kt | val Migration1To2 | }

A new column must allow null or have a default, because old rows have to put something there. For adding columns or tables, `@AutoMigration` can write this for you. Renames and deletes need a hint from you, as Room cannot tell a rename from a delete plus an add.

## Prove it

:::file 2-mid-fieldnotes/shared/src/jvmTest/kotlin/dev/fieldnotes/M2StorageTest.kt | @Test fun version_1_notes_survive | }

The test builds a **real old database**, puts a note in it, opens it with the new code and compares every field. A test that starts from an empty database proves only that the SQL has no typing errors.

When Room opens the file, it also compares the result with what the entities expect. A migration that forgets a column fails right there, with both versions printed.

:::gaps add a required column to a table that has rows
```kotlin
val Migration2To3 = object : Migration([[2]], [[3]]) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "[[ALTER||alter]] TABLE notes ADD COLUMN pinned INTEGER NOT NULL [[DEFAULT 0||default 0||DEFAULT (0)]]"
        )
    }
}
```
hint: The numbers are the version it starts from and the version it produces.
hint: Existing rows need a value. In SQLite, a Boolean is stored as 0 or 1.
why: `NOT NULL` without a default fails as soon as the table has one row. It would pass in a test with an empty table and fail for every real user. Add `@ColumnInfo(defaultValue = "0")` to the entity as well. Then new installs get the same table as upgraded ones, and Room checks the default too.
:::

:::quiz You shipped version 2 with a mistake in its migration. What do you do?
- Correct that migration and release it once more | Phones already on version 2 will never run it again.
* Leave it, and repair the data in version 3 | Right. Every phone, broken or not, passes through the next step.
- Lower the version number, so it will run again | Room refuses to open a file that is newer than the code.
:::

:::quiz Which test gives real confidence in a migration?
- One that creates version 2 and writes to it | It never runs the migration.
- One that runs the SQL on a table with no rows | Most migrations work on an empty table.
* One that opens an old file with rows inside | Right. It is what happens on a user's phone.
:::

:::steps Do it now
- Finish the migration part of milestone 2 in [FieldNotes](P:2-mid-fieldnotes/README.md).
- Delete the `ALTER TABLE` line and run the test. Read what Room prints, then put the line back.
:::
