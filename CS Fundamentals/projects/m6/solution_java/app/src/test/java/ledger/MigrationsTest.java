package ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MigrationsTest {
    @TempDir
    Path tmp;

    @Test
    void appliesEachMigrationOnceAcrossRestarts() throws Exception {
        Db db = new Db(tmp.resolve("m.db"));
        assertEquals(List.of("001_init", "002_add_transfer_memo"), Migrations.migrate(db));
        assertEquals(List.of(), Migrations.migrate(db));          // second start: nothing to do
        var health = new Ledger(db).health();
        assertEquals(2, health.schemaVersion());
        assertEquals(List.of("001_init", "002_add_transfer_memo"), health.migrations());
    }
}
