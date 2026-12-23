package backend

import java.sql.Connection
import java.sql.SQLException
import kotlin.concurrent.thread
import kotlin.test.*

/** Not an exercise. Read it next to Lesson 41, change it, and run it again. */
class IsolationDemoTest {
    @BeforeTest fun setUp() = Db.reset(
        "DROP TABLE IF EXISTS accounts, doctors",
        "CREATE TABLE accounts(id INT PRIMARY KEY, balance INT)", "INSERT INTO accounts VALUES (1, 100), (2, 100)",
        "CREATE TABLE doctors(name TEXT PRIMARY KEY, on_call BOOLEAN)", "INSERT INTO doctors VALUES ('ada', true), ('bob', true)",
    )

    private fun open(level: Int): Connection = Db.source.connection.apply { autoCommit = false; transactionIsolation = level }
    private fun balance(c: Connection) = c.ints("SELECT balance FROM accounts WHERE id = 1").single()
    private fun sqlState(block: () -> Unit) = try { block(); "ok" } catch (e: SQLException) { e.sqlState }

    @Test fun `READ COMMITTED sees new commits and loses updates`() {
        val a = open(Connection.TRANSACTION_READ_COMMITTED)
        val b = open(Connection.TRANSACTION_READ_COMMITTED)
        val seenByA = balance(a)
        val seenByB = balance(b)
        b.update("UPDATE accounts SET balance = ? WHERE id = 1", seenByB - 30); b.commit()
        assertEquals(70, balance(a), "The second read in the same transaction already differs")
        a.update("UPDATE accounts SET balance = ? WHERE id = 1", seenByA - 50); a.commit()
        assertEquals(50, balance(a), "It should be 20: B's withdrawal is gone")
        a.close(); b.close()
    }

    @Test fun `REPEATABLE READ keeps its snapshot and refuses the lost update`() {
        val a = open(Connection.TRANSACTION_REPEATABLE_READ)
        val b = open(Connection.TRANSACTION_REPEATABLE_READ)
        balance(a)
        b.update("UPDATE accounts SET balance = balance - 30 WHERE id = 1"); b.commit()
        assertEquals(100, balance(a))
        assertEquals("40001", sqlState { a.update("UPDATE accounts SET balance = 50 WHERE id = 1") })
        a.rollback(); a.close(); b.close()
    }

    /** Each doctor may leave if someone else is still on call. Both leave at the same moment. */
    private fun bothLeave(level: Int): Pair<String, Int> {
        val a = open(level)
        val b = open(level)
        fun leave(c: Connection, name: String) {
            val onCall = c.ints("SELECT count(*)::int FROM doctors WHERE on_call").single()
            if (onCall > 1) c.update("UPDATE doctors SET on_call = false WHERE name = ?", name)
        }
        val state = sqlState { leave(a, "ada"); leave(b, "bob"); a.commit(); b.commit() }
        b.rollback(); a.close(); b.close()
        return state to Db.source.tx { c -> c.ints("SELECT count(*)::int FROM doctors WHERE on_call").single() }
    }

    @Test fun `REPEATABLE READ allows write skew`() =
        assertEquals("ok" to 0, bothLeave(Connection.TRANSACTION_REPEATABLE_READ))

    @Test fun `SERIALIZABLE refuses write skew`() =
        assertEquals("40001" to 1, bothLeave(Connection.TRANSACTION_SERIALIZABLE))

    @Test fun `opposite row order deadlocks, and one side is cancelled`() {
        val a = open(Connection.TRANSACTION_READ_COMMITTED)
        val b = open(Connection.TRANSACTION_READ_COMMITTED)
        a.update("UPDATE accounts SET balance = balance - 1 WHERE id = 1")
        b.update("UPDATE accounts SET balance = balance - 1 WHERE id = 2")
        var other = ""
        val t = thread { other = sqlState { a.update("UPDATE accounts SET balance = balance + 1 WHERE id = 2") }; if (other != "ok") a.rollback() }
        Thread.sleep(100)
        val mine = sqlState { b.update("UPDATE accounts SET balance = balance + 1 WHERE id = 1") }
        if (mine != "ok") b.rollback()
        t.join()
        assertEquals(setOf("ok", "40P01"), setOf(mine, other))
        a.rollback(); b.rollback(); a.close(); b.close()
    }
}
