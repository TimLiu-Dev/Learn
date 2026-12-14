package ledger

import java.nio.file.Path

/**
 * The migration convention (L59 goes deeper):
 * - numbered SQL files under src/main/resources/migrations/, applied in order: 001_init.sql, 002_...;
 * - a table `schema_version(version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL)`
 *   with one row per applied file (version 1, name "001_init", ...);
 * - at startup, apply only the files whose number is not in schema_version yet, each in its own
 *   transaction together with its schema_version row;
 * - never edit a file that has shipped: add a new one.
 */
object Migrations {
    /** In order. Load each one with Migrations::class.java.getResourceAsStream("/migrations/$name"). */
    val FILES = listOf("001_init.sql", "002_add_transfer_memo.sql")

    /** Applies every migration the database doesn't have yet; returns the names applied by this call. */
    fun migrate(dbFile: Path): List<String> =
        TODO("M1: apply migrations/001_init.sql and 002_add_transfer_memo.sql to $dbFile, recording each in schema_version")
}
