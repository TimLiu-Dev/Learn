package ledger;

import java.nio.file.Path;
import java.util.List;

/**
 * The migration convention (L59 goes deeper):
 * <ul>
 *   <li>numbered SQL files under src/main/resources/migrations/, applied in order: 001_init.sql, 002_...;</li>
 *   <li>a table {@code schema_version(version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL)}
 *       with one row per applied file (version 1, name "001_init", ...);</li>
 *   <li>at startup, apply only the files whose number is not in schema_version yet, each in its own
 *       transaction together with its schema_version row;</li>
 *   <li>never edit a file that has shipped: add a new one.</li>
 * </ul>
 */
final class Migrations {
    /** In order. Load each one with Migrations.class.getResourceAsStream("/migrations/" + name). */
    static final List<String> FILES = List.of("001_init.sql", "002_add_transfer_memo.sql");

    private Migrations() {}

    /** Applies every migration the database doesn't have yet; returns the names applied by this call. */
    static List<String> migrate(Path dbFile) {
        throw new UnsupportedOperationException(
            "TODO M1: apply migrations/001_init.sql and 002_add_transfer_memo.sql to " + dbFile
                + ", recording each in schema_version");
    }
}
