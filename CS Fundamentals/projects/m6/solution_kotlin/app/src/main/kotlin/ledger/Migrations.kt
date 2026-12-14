package ledger

import java.sql.Connection
import java.time.Instant

/**
 * The project's tiny migration convention (L59 goes deeper): numbered SQL files on the classpath under
 * `migrations/`, and a `schema_version` table that records which ones have run. Each file runs in its own
 * transaction together with its `schema_version` row, so a crash mid-migration leaves the database at the
 * previous version, never half-migrated.
 */
object Migrations {
    /** In order. Add a file here and under resources/migrations/; never edit one that has shipped. */
    val FILES = listOf("001_init.sql", "002_add_transfer_memo.sql")

    data class Applied(val version: Int, val name: String)

    /** Applies every migration newer than the database's version; returns the names it applied now. */
    fun migrate(db: Db): List<String> = db.open().use { c ->
        c.createStatement().use {
            it.execute("CREATE TABLE IF NOT EXISTS schema_version (" +
                "version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL) STRICT")
        }
        FILES.mapNotNull { file ->
            val version = file.take(3).toInt()
            val name = file.removeSuffix(".sql")
            c.autoCommit = false                               // BEGIN IMMEDIATE: one migrator at a time
            try {
                val ranNow = if (isApplied(c, version)) null else {   // re-checked under the write lock
                    c.createStatement().use { it.executeUpdate(load(file)) }
                    c.prepareStatement("INSERT INTO schema_version (version, name, applied_at) VALUES (?, ?, ?)").use {
                        it.setInt(1, version)
                        it.setString(2, name)
                        it.setString(3, Instant.now().toString())
                        it.executeUpdate()
                    }
                    name
                }
                c.commit()
                ranNow
            } catch (e: Throwable) {
                c.rollback()
                throw e
            } finally {
                c.autoCommit = true
            }
        }
    }

    fun applied(c: Connection): List<Applied> =
        c.createStatement().use { s ->
            s.executeQuery("SELECT version, name FROM schema_version ORDER BY version").use { r ->
                buildList { while (r.next()) add(Applied(r.getInt(1), r.getString(2))) }
            }
        }

    private fun isApplied(c: Connection, version: Int): Boolean =
        c.prepareStatement("SELECT 1 FROM schema_version WHERE version = ?").use { ps ->
            ps.setInt(1, version)
            ps.executeQuery().use { it.next() }
        }

    private fun load(file: String): String =
        Migrations::class.java.getResourceAsStream("/migrations/$file")?.use { it.readBytes().decodeToString() }
            ?: error("missing resource migrations/$file")
}
