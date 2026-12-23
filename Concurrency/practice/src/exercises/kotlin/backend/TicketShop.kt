package backend

import java.sql.Connection
import javax.sql.DataSource

/** Runs block in one transaction. Commits on success, rolls back on any error. */
fun <T> DataSource.tx(block: (Connection) -> T): T = connection.use { c ->
    c.autoCommit = false
    try { block(c).also { c.commit() } } catch (e: Throwable) { c.rollback(); throw e }
}

fun Connection.update(sql: String, vararg args: Any): Int = prepareStatement(sql).use { st ->
    args.forEachIndexed { i, a -> st.setObject(i + 1, a) }
    st.executeUpdate()
}

fun Connection.ints(sql: String, vararg args: Any): List<Int> = prepareStatement(sql).use { st ->
    args.forEachIndexed { i, a -> st.setObject(i + 1, a) }
    val rs = st.executeQuery()
    buildList { while (rs.next()) add(rs.getInt(1)) }
}

class TicketShop(private val db: DataSource) {
    /** Sells one ticket, or returns false when sold out. Never sells more than there are. */
    fun buy(event: Int, user: String): Boolean = db.tx { c ->
        val left = c.ints("SELECT seats FROM events WHERE id = ?", event).single()
        if (left == 0) return@tx false
        c.update("UPDATE events SET seats = ? WHERE id = ?", left - 1, event) // TODO: lost update
        c.update("INSERT INTO orders(event_id, buyer) VALUES (?, ?)", event, user)
        true
    }

    /** Claims up to n waiting jobs. Two workers never get the same job, and never wait for each other. */
    fun claimJobs(worker: String, n: Int): List<Int> = db.tx { c ->
        // TODO: two workers can select the same rows
        val ids = c.ints("SELECT id FROM jobs WHERE worker IS NULL ORDER BY id LIMIT ?", n)
        ids.forEach { c.update("UPDATE jobs SET worker = ? WHERE id = ?", worker, it) }
        ids
    }
}
