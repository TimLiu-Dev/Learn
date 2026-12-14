package ledger

import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager

/**
 * Hands out SQLite connections, one per unit of work (L36).
 *
 * Concurrency design: every write runs in a `BEGIN IMMEDIATE` transaction, which takes SQLite's single
 * write lock at BEGIN. Writers queue up (for at most the busy timeout) instead of reading under a shared
 * lock and then failing to upgrade it with SQLITE_BUSY. Readers never wait: in WAL mode they read a
 * snapshot while a writer works.
 */
class Db(file: Path) {
    private val base = "jdbc:sqlite:${file.toAbsolutePath()}"
    private val pragmas = "busy_timeout=10000&journal_mode=WAL&synchronous=FULL&foreign_keys=true"
    private val writeUrl = "$base?transaction_mode=IMMEDIATE&$pragmas"
    private val readUrl = "$base?$pragmas"

    /** Runs [work] in one write transaction: all of it commits, or none of it does. */
    fun <T> write(work: (Connection) -> T): T = DriverManager.getConnection(writeUrl).use { c ->
        c.autoCommit = false                                   // the driver sends BEGIN IMMEDIATE
        try {
            work(c).also { c.commit() }
        } catch (e: Throwable) {
            c.rollback()
            throw e
        }
    }

    /** Runs [work] in one read transaction, so every query in it sees the same snapshot. */
    fun <T> read(work: (Connection) -> T): T = DriverManager.getConnection(readUrl).use { c ->
        c.autoCommit = false                                   // BEGIN (deferred): a read snapshot
        try {
            work(c)
        } finally {
            c.rollback()                                       // nothing to keep; ends the snapshot
        }
    }

    /** A connection in auto-commit mode with the write settings, for the migration runner. */
    fun open(): Connection = DriverManager.getConnection(writeUrl)
}
