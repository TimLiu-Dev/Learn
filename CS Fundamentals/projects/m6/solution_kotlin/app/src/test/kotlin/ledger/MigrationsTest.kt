package ledger

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir

class MigrationsTest {
    @TempDir
    lateinit var tmp: Path

    @Test
    fun `applies each migration once across restarts`() {
        val db = Db(tmp.resolve("m.db"))
        assertEquals(listOf("001_init", "002_add_transfer_memo"), Migrations.migrate(db))
        assertEquals(emptyList(), Migrations.migrate(db))       // second start: nothing to do
        val health = Ledger(db).health()
        assertEquals(2, health.schemaVersion)
        assertEquals(listOf("001_init", "002_add_transfer_memo"), health.migrations)
    }
}
