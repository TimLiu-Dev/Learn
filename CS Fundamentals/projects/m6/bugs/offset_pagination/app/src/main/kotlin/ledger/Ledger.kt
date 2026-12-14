package ledger

import java.sql.Connection
import java.sql.ResultSet
import java.sql.Types
import java.time.Instant

/** The ledger's rules, on top of SQLite. Knows nothing about HTTP or JSON. */
class Ledger(private val db: Db) {
    private val transferColumns = "id, from_id, to_id, amount, currency, memo"

    fun createAccount(a: NewAccount): Account = db.write { c ->
        c.prepareStatement("INSERT INTO accounts (owner, currency, balance) VALUES (?, ?, ?) RETURNING id").use { ps ->
            ps.setString(1, a.owner)
            ps.setString(2, a.currency)
            ps.setLong(3, a.openingBalance)
            ps.executeQuery().use { r ->
                r.next()
                Account(r.getLong(1), a.owner, a.currency, a.openingBalance)
            }
        }
    }

    fun account(id: Long): Account? = db.read { c -> c.account(id) }

    /**
     * Moves money in ONE write transaction: the idempotency check, both balance updates, the transfer row
     * and the idempotency-key row commit together or not at all. Because the transaction holds SQLite's
     * write lock from BEGIN, no other transfer can run between our read and our write.
     */
    fun transfer(key: String, req: TransferRequest): TransferResult = db.write { c ->
        c.replay(key, req)?.let { return@write it }

        val from = c.account(req.from) ?: return@write TransferResult.UnknownAccount("from", req.from)
        val to = c.account(req.to) ?: return@write TransferResult.UnknownAccount("to", req.to)
        if (from.currency != to.currency) return@write TransferResult.CurrencyMismatch(from.currency, to.currency)
        // The guard is in the WHERE clause, so the check and the debit are one statement (L36).
        if (c.update("UPDATE accounts SET balance = balance - ? WHERE id = ? AND balance >= ?",
                req.amount, from.id, req.amount) == 0) {
            return@write TransferResult.InsufficientFunds(from.balance)
        }
        c.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", req.amount, to.id)
        val t = c.insertTransfer(req, from.currency)
        c.prepareStatement("INSERT INTO idempotency_keys (key, fingerprint, transfer_id) VALUES (?, ?, ?)").use {
            it.setString(1, key)
            it.setString(2, req.fingerprint)
            it.setLong(3, t.id)
            it.executeUpdate()
        }
        TransferResult.Done(t, replayed = false)
    }

    /** Newest first. BUG: [after] is an OFFSET (how many rows to skip), not the id of the last row seen. */
    fun transfers(account: Long?, after: Long?, limit: Int): Page? = db.read { c ->
        if (account != null && c.account(account) == null) return@read null
        val where = if (account == null) "1 = 1" else "(from_id = ? OR to_id = ?)"
        val offset = after ?: 0
        val items = c.prepareStatement("SELECT $transferColumns FROM transfers WHERE $where ORDER BY id DESC LIMIT ? OFFSET ?").use { ps ->
            var i = 1
            if (account != null) {
                ps.setLong(i++, account)
                ps.setLong(i++, account)
            }
            ps.setInt(i++, limit)
            ps.setLong(i, offset)
            ps.executeQuery().use { r -> buildList { while (r.next()) add(r.toTransfer()) } }
        }
        Page(items, next = if (items.size == limit) (offset + limit).toString() else null)
    }

    /** Both queries run in one read transaction, so they describe the same moment. */
    fun audit(): Audit = db.read { c ->
        val totals = c.prepareStatement("SELECT currency, SUM(balance) FROM accounts GROUP BY currency ORDER BY currency").use { ps ->
            ps.executeQuery().use { r -> buildMap { while (r.next()) put(r.getString(1), r.getLong(2)) } }
        }
        val count = c.prepareStatement("SELECT COUNT(*) FROM transfers").use { ps ->
            ps.executeQuery().use { r -> r.next(); r.getLong(1) }
        }
        Audit(totals, count)
    }

    fun health(): Health = db.read { c ->
        val applied = Migrations.applied(c)
        Health("ok", applied.lastOrNull()?.version ?: 0, applied.map { it.name })
    }

    // ---- helpers; all of them run inside a transaction that the caller opened ----

    private fun Connection.replay(key: String, req: TransferRequest): TransferResult? =
        prepareStatement("SELECT fingerprint, transfer_id FROM idempotency_keys WHERE key = ?").use { ps ->
            ps.setString(1, key)
            ps.executeQuery().use { r ->
                when {
                    !r.next() -> null
                    r.getString(1) != req.fingerprint -> TransferResult.KeyReused
                    else -> TransferResult.Done(transferById(r.getLong(2)), replayed = true)
                }
            }
        }

    private fun Connection.account(id: Long): Account? =
        prepareStatement("SELECT id, owner, currency, balance FROM accounts WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { r ->
                if (r.next()) Account(r.getLong(1), r.getString(2), r.getString(3), r.getLong(4)) else null
            }
        }

    private fun Connection.insertTransfer(req: TransferRequest, currency: String): Transfer =
        prepareStatement("INSERT INTO transfers (from_id, to_id, amount, currency, memo, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING id").use { ps ->
            ps.setLong(1, req.from)
            ps.setLong(2, req.to)
            ps.setLong(3, req.amount)
            ps.setString(4, currency)
            if (req.memo == null) ps.setNull(5, Types.VARCHAR) else ps.setString(5, req.memo)
            ps.setString(6, Instant.now().toString())
            ps.executeQuery().use { r ->
                r.next()
                Transfer(r.getLong(1), req.from, req.to, req.amount, currency, req.memo)
            }
        }

    private fun Connection.transferById(id: Long): Transfer =
        prepareStatement("SELECT $transferColumns FROM transfers WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { r -> r.next(); r.toTransfer() }
        }

    private fun ResultSet.toTransfer() =
        Transfer(getLong(1), getLong(2), getLong(3), getLong(4), getString(5), getString(6))

    private fun Connection.update(sql: String, vararg args: Long): Int =
        prepareStatement(sql).use { ps ->
            args.forEachIndexed { i, v -> ps.setLong(i + 1, v) }
            ps.executeUpdate()
        }
}
