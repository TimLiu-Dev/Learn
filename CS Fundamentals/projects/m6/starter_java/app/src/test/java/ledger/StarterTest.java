package ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Examples of the testing style: a fresh SQLite file per test in a @TempDir, no shared state. */
class StarterTest {
    @TempDir
    Path tmp;

    @Test
    void theMigrationFilesAreOnTheClasspath() {
        for (String file : Migrations.FILES) {
            assertNotNull(Migrations.class.getResourceAsStream("/migrations/" + file), file);
        }
    }

    @Test
    void aFreshDatabaseOpensInWalMode() throws Exception {
        String url = "jdbc:sqlite:" + tmp.resolve("t.db") + "?journal_mode=WAL&busy_timeout=10000";
        try (var c = DriverManager.getConnection(url);
             var r = c.createStatement().executeQuery("PRAGMA journal_mode")) {
            r.next();
            assertEquals("wal", r.getString(1));
        }
    }

    @Test   // fails until you write Migrations.migrate (M1)
    void migrateAppliesBothFilesOnceAndThenNothing() {
        Path db = tmp.resolve("m.db");
        assertEquals(List.of("001_init", "002_add_transfer_memo"), Migrations.migrate(db));
        assertEquals(List.of(), Migrations.migrate(db));
    }
}
