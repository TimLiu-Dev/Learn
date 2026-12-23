package backend

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import javax.sql.DataSource

/** One PostgreSQL for the whole test run. */
object Db {
    private val pg = EmbeddedPostgres.builder().start()
    val source: DataSource = pg.postgresDatabase

    fun reset(vararg sql: String) = source.tx { c -> sql.forEach { c.createStatement().use { st -> st.execute(it) } } }
}
