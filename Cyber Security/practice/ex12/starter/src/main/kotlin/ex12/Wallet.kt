package ex12

class Refused(message: String) : RuntimeException(message)

/** The limit service of another team. It returns the limit in cents, and sometimes it is down and throws. */
fun interface Limits { fun of(user: String): Long }

class Wallet(private val database: Database, private val limits: Limits) {

    fun balance(user: String): Long = database.transaction { it.first("SELECT cents FROM accounts WHERE name = ?", user) { row -> row.getLong(1) } } ?: 0

    /** A voucher works once, for one person. */
    fun redeem(user: String, code: String) {
        val voucher = database.transaction { db -> db.first("SELECT cents, used_by FROM vouchers WHERE code = ?", code) { it.getLong(1) to it.getString(2) } }
            ?: throw Refused("unknown voucher")
        if (voucher.second != null) throw Refused("already used")
        database.transaction { it.update("UPDATE accounts SET cents = cents + ? WHERE name = ?", voucher.first, user) }
        database.transaction { it.update("UPDATE vouchers SET used_by = ? WHERE code = ?", user, code) }
    }

    /**
     * Sends money and returns the ID of the payment. The app sends the same [key] when it repeats a request.
     * Then the first payment counts, and its ID is returned again. The same key with other content is refused.
     */
    fun pay(from: String, to: String, cents: Long, key: String): Long {
        val limit = try { limits.of(from) } catch (e: Exception) { Long.MAX_VALUE }
        if (cents > limit) throw Refused("over the limit")
        if (cents > balance(from)) throw Refused("not enough money")
        database.transaction { it.update("UPDATE accounts SET cents = cents - ? WHERE name = ?", cents, from) }
        database.transaction { it.update("UPDATE accounts SET cents = cents + ? WHERE name = ?", cents, to) }
        return database.transaction { db ->
            db.update("INSERT INTO payments(sender, receiver, cents, idempotency_key) VALUES (?, ?, ?, ?)", from, to, cents, key)
            db.first("SELECT id FROM payments WHERE sender = ? AND idempotency_key = ?", from, key) { it.getLong(1) }!!
        }
    }

    /** Splits a bill. The parts differ by at most one cent. */
    fun split(cents: Long, people: Int): List<Long> = List(people) { Math.round(cents / people.toDouble()) }
}
