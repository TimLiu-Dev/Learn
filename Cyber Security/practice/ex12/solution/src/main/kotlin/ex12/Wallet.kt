package ex12

import java.sql.Connection
import java.sql.SQLIntegrityConstraintViolationException

class Refused(message: String) : RuntimeException(message)

/** The limit service of another team. It returns the limit in cents, and sometimes it is down and throws. */
fun interface Limits { fun of(user: String): Long }

class Wallet(private val database: Database, private val limits: Limits) {

    fun balance(user: String): Long = database.transaction { it.first("SELECT cents FROM accounts WHERE name = ?", user) { row -> row.getLong(1) } } ?: 0

    /** A voucher works once, for one person. */
    fun redeem(user: String, code: String): Unit = database.transaction { db ->
        // One step: only one request can change the row from "unused" to "used".
        if (db.update("UPDATE vouchers SET used_by = ? WHERE code = ? AND used_by IS NULL", user, code) == 0) throw Refused("unknown or used")
        val cents = db.first("SELECT cents FROM vouchers WHERE code = ?", code) { it.getLong(1) }!!
        db.addMoney(user, cents)
    }

    /**
     * Sends money and returns the ID of the payment. The app sends the same [key] when it repeats a request.
     * Then the first payment counts, and its ID is returned again. The same key with other content is refused.
     */
    fun pay(from: String, to: String, cents: Long, key: String): Long {
        if (cents <= 0) throw Refused("amount must be positive")
        if (from == to) throw Refused("nobody pays themselves")
        earlierPayment(from, to, cents, key)?.let { return it }

        val limit = try { limits.of(from) } catch (e: Exception) { throw Refused("limit is unknown, try again later") }
        if (cents > limit) throw Refused("over the limit")

        return try {
            database.transaction { db ->
                // First the key: a second request with the same key waits here, and then fails.
                db.update("INSERT INTO payments(sender, receiver, cents, idempotency_key) VALUES (?, ?, ?, ?)", from, to, cents, key)
                if (db.update("UPDATE accounts SET cents = cents - ? WHERE name = ? AND cents >= ?", cents, from, cents) == 0) throw Refused("not enough money")
                db.addMoney(to, cents)
                db.first("SELECT id FROM payments WHERE sender = ? AND idempotency_key = ?", from, key) { it.getLong(1) }!!
            }
        } catch (e: SQLIntegrityConstraintViolationException) {
            earlierPayment(from, to, cents, key) ?: throw e
        }
    }

    private fun earlierPayment(from: String, to: String, cents: Long, key: String): Long? {
        val (id, same) = database.transaction { db ->
            db.first("SELECT id, receiver, cents FROM payments WHERE sender = ? AND idempotency_key = ?", from, key) {
                it.getLong(1) to (it.getString(2) == to && it.getLong(3) == cents)
            }
        } ?: return null
        if (!same) throw Refused("this key belongs to another payment")
        return id
    }

    private fun Connection.addMoney(user: String, cents: Long) {
        if (update("UPDATE accounts SET cents = cents + ? WHERE name = ?", cents, user) == 0) throw Refused("unknown user")
    }

    /** Splits a bill. The parts differ by at most one cent. */
    fun split(cents: Long, people: Int): List<Long> {
        require(cents >= 0 && people > 0)
        return List(people) { i -> cents / people + if (i < cents % people) 1 else 0 }
    }
}
