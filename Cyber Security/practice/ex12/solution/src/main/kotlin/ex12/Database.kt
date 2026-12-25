package ex12

import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

/** A small helper around a real database (H2, in memory). There is nothing to change in this file. */
class Database(name: String) {
    private val url = "jdbc:h2:mem:$name;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"

    init {
        transaction {
            it.createStatement().execute(
                """
                CREATE TABLE accounts(name VARCHAR PRIMARY KEY, cents BIGINT NOT NULL);
                CREATE TABLE vouchers(code VARCHAR PRIMARY KEY, cents BIGINT NOT NULL, used_by VARCHAR);
                CREATE TABLE payments(id BIGINT AUTO_INCREMENT PRIMARY KEY, sender VARCHAR NOT NULL, receiver VARCHAR NOT NULL,
                    cents BIGINT NOT NULL, idempotency_key VARCHAR NOT NULL, UNIQUE(sender, idempotency_key));
                INSERT INTO accounts VALUES ('ana', 10000), ('ben', 500);
                INSERT INTO vouchers VALUES ('SUMMER20', 2000, NULL);
                """,
            )
        }
    }

    /** Runs [work] in one transaction. If it throws, all its changes are taken back. */
    fun <T> transaction(work: (Connection) -> T): T = DriverManager.getConnection(url).use { connection ->
        connection.autoCommit = false
        try {
            work(connection).also { connection.commit() }
        } catch (e: Throwable) {
            connection.rollback()
            throw e
        }
    }
}

/** Returns the number of changed rows. */
fun Connection.update(sql: String, vararg values: Any?): Int = prepareStatement(sql).use { statement ->
    values.forEachIndexed { i, value -> statement.setObject(i + 1, value) }
    statement.executeUpdate()
}

/** Returns the first row, or null. */
fun <T> Connection.first(sql: String, vararg values: Any?, read: (ResultSet) -> T): T? = prepareStatement(sql).use { statement ->
    values.forEachIndexed { i, value -> statement.setObject(i + 1, value) }
    statement.executeQuery().let { rows -> if (rows.next()) read(rows) else null }
}
