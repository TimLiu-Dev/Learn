package ledger

import java.nio.file.Path
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.jupiter.api.io.TempDir

/** Examples of the testing style: a fresh SQLite file per test in a @TempDir, no shared state. */
class StarterTest {
    @TempDir
    lateinit var tmp: Path

    @Test
    fun `the migration files are on the classpath`() {
        Migrations.FILES.forEach { assertNotNull(Migrations::class.java.getResourceAsStream("/migrations/$it"), it) }
    }

    @Test
    fun `a fresh database opens in WAL mode`() {
        val url = "jdbc:sqlite:${tmp.resolve("t.db")}?journal_mode=WAL&busy_timeout=10000"
        DriverManager.getConnection(url).use { c ->
            c.createStatement().executeQuery("PRAGMA journal_mode").use { r ->
                r.next()
                assertEquals("wal", r.getString(1))
            }
        }
    }

    @Test   // fails until you write Migrations.migrate (M1)
    fun `migrate applies both files once and then nothing`() {
        val db = tmp.resolve("m.db")
        assertEquals(listOf("001_init", "002_add_transfer_memo"), Migrations.migrate(db))
        assertEquals(emptyList(), Migrations.migrate(db))
    }
}
