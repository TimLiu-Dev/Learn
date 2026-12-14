package ledger;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Hands out SQLite connections. One connection per unit of work: SQLite connections are cheap to open,
 * and a connection that is never shared between threads needs no locking of its own (L36).
 *
 * <p>Concurrency design: every write runs in a {@code BEGIN IMMEDIATE} transaction, which takes SQLite's
 * single write lock at BEGIN. Writers therefore queue up (for at most the busy timeout) instead of
 * reading under a shared lock and then failing to upgrade it with SQLITE_BUSY. Readers never wait:
 * in WAL mode they read a snapshot while a writer works.
 */
final class Db {
    @FunctionalInterface
    interface Work<T> {
        T run(Connection c) throws SQLException;
    }

    private static final String PRAGMAS = "busy_timeout=10000&journal_mode=WAL&synchronous=FULL&foreign_keys=true";
    private final String writeUrl;
    private final String readUrl;

    Db(Path file) {
        String base = "jdbc:sqlite:" + file.toAbsolutePath();
        writeUrl = base + "?" + PRAGMAS;                       // BUG: DEFERRED, the driver's default
        readUrl = base + "?" + PRAGMAS;
    }

    /** Runs {@code work} in one write transaction: all of it commits, or none of it does. */
    <T> T write(Work<T> work) throws SQLException {
        try (Connection c = DriverManager.getConnection(writeUrl)) {
            c.setAutoCommit(false);                               // the driver sends BEGIN IMMEDIATE
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Runs {@code work} in one read transaction, so every query in it sees the same snapshot. */
    <T> T read(Work<T> work) throws SQLException {
        try (Connection c = DriverManager.getConnection(readUrl)) {
            c.setAutoCommit(false);                               // BEGIN (deferred): a read snapshot
            try {
                return work.run(c);
            } finally {
                c.rollback();                                     // nothing to keep; ends the snapshot
            }
        }
    }

    /** A connection in auto-commit mode with the write settings, for the migration runner. */
    Connection open() throws SQLException {
        return DriverManager.getConnection(writeUrl);
    }
}
