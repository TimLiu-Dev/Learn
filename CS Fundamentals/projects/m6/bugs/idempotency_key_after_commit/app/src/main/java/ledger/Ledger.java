package ledger;

import ledger.Model.Account;
import ledger.Model.Audit;
import ledger.Model.Health;
import ledger.Model.NewAccount;
import ledger.Model.Page;
import ledger.Model.Transfer;
import ledger.Model.TransferRequest;
import ledger.Model.TransferResult;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The ledger's rules, on top of SQLite. Knows nothing about HTTP or JSON. */
final class Ledger {
    private static final String TRANSFER_COLUMNS = "id, from_id, to_id, amount, currency, memo";
    private final Db db;

    Ledger(Db db) {
        this.db = db;
    }

    Account createAccount(NewAccount a) throws SQLException {
        return db.write(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO accounts (owner, currency, balance) VALUES (?, ?, ?) RETURNING id")) {
                ps.setString(1, a.owner());
                ps.setString(2, a.currency());
                ps.setLong(3, a.openingBalance());
                try (ResultSet r = ps.executeQuery()) {
                    r.next();
                    return new Account(r.getLong(1), a.owner(), a.currency(), a.openingBalance());
                }
            }
        });
    }

    Optional<Account> account(long id) throws SQLException {
        return db.read(c -> Optional.ofNullable(account(c, id)));
    }

    /**
     * Moves money in ONE write transaction: the idempotency check, both balance updates, the transfer row
     * and the idempotency-key row commit together or not at all. Because the transaction holds SQLite's
     * write lock from BEGIN, no other transfer can run between our read and our write.
     */
    TransferResult transfer(String key, TransferRequest req) throws SQLException {
        // BUG: the key is checked in one transaction and stored in another, after the transfer committed.
        Optional<TransferResult> replay = db.read(c -> replay(c, key, req));
        if (replay.isPresent()) return replay.get();
        TransferResult result = db.write(c -> {

            Account from = account(c, req.from());
            if (from == null) return new TransferResult.UnknownAccount("from", req.from());
            Account to = account(c, req.to());
            if (to == null) return new TransferResult.UnknownAccount("to", req.to());
            if (!from.currency().equals(to.currency())) {
                return new TransferResult.CurrencyMismatch(from.currency(), to.currency());
            }
            // The guard is in the WHERE clause, so the check and the debit are one statement (L36).
            if (update(c, "UPDATE accounts SET balance = balance - ? WHERE id = ? AND balance >= ?",
                    req.amount(), from.id(), req.amount()) == 0) {
                return new TransferResult.InsufficientFunds(from.balance());
            }
            update(c, "UPDATE accounts SET balance = balance + ? WHERE id = ?", req.amount(), to.id());
            return new TransferResult.Done(insertTransfer(c, req, from.currency()), false);
        });
        if (result instanceof TransferResult.Done(var t, var replayed)) {
            db.write(c -> {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT OR IGNORE INTO idempotency_keys (key, fingerprint, transfer_id) VALUES (?, ?, ?)")) {
                    ps.setString(1, key);
                    ps.setString(2, req.fingerprint());
                    ps.setLong(3, t.id());
                    return ps.executeUpdate();
                }
            });
        }
        return result;
    }

    /** Newest first. {@code after} is the id of the last transfer on the previous page, or null. */
    Optional<Page> transfers(Long account, Long after, int limit) throws SQLException {
        return db.read(c -> {
            if (account != null && account(c, account) == null) return Optional.empty();
            String where = account == null ? "id < ?" : "(from_id = ? OR to_id = ?) AND id < ?";
            String sql = "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE " + where
                + " ORDER BY id DESC LIMIT ?";
            List<Transfer> items = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int i = 1;
                if (account != null) {
                    ps.setLong(i++, account);
                    ps.setLong(i++, account);
                }
                ps.setLong(i++, after == null ? Long.MAX_VALUE : after);
                ps.setInt(i, limit);
                try (ResultSet r = ps.executeQuery()) {
                    while (r.next()) items.add(transfer(r));
                }
            }
            String next = items.size() == limit ? Long.toString(items.getLast().id()) : null;
            return Optional.of(new Page(items, next));
        });
    }

    /** Both queries run in one read transaction, so they describe the same moment. */
    Audit audit() throws SQLException {
        return db.read(c -> {
            Map<String, Long> totals = new LinkedHashMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT currency, SUM(balance) FROM accounts GROUP BY currency ORDER BY currency");
                 ResultSet r = ps.executeQuery()) {
                while (r.next()) totals.put(r.getString(1), r.getLong(2));
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM transfers");
                 ResultSet r = ps.executeQuery()) {
                r.next();
                return new Audit(totals, r.getLong(1));
            }
        });
    }

    Health health() throws SQLException {
        return db.read(c -> {
            List<Migrations.Applied> applied = Migrations.applied(c);
            int version = applied.isEmpty() ? 0 : applied.getLast().version();
            return new Health("ok", version, applied.stream().map(Migrations.Applied::name).toList());
        });
    }

    // ---- helpers; all of them run inside a transaction that the caller opened ----

    private static Optional<TransferResult> replay(Connection c, String key, TransferRequest req)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT fingerprint, transfer_id FROM idempotency_keys WHERE key = ?")) {
            ps.setString(1, key);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) return Optional.empty();
                if (!r.getString(1).equals(req.fingerprint())) return Optional.of(new TransferResult.KeyReused());
                return Optional.of(new TransferResult.Done(transferById(c, r.getLong(2)), true));
            }
        }
    }

    private static Account account(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, owner, currency, balance FROM accounts WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? new Account(r.getLong(1), r.getString(2), r.getString(3), r.getLong(4)) : null;
            }
        }
    }

    private static Transfer insertTransfer(Connection c, TransferRequest req, String currency) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO transfers (from_id, to_id, amount, currency, memo, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id")) {
            ps.setLong(1, req.from());
            ps.setLong(2, req.to());
            ps.setLong(3, req.amount());
            ps.setString(4, currency);
            if (req.memo() == null) ps.setNull(5, Types.VARCHAR); else ps.setString(5, req.memo());
            ps.setString(6, Instant.now().toString());
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return new Transfer(r.getLong(1), req.from(), req.to(), req.amount(), currency, req.memo());
            }
        }
    }

    private static Transfer transferById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return transfer(r);
            }
        }
    }

    private static Transfer transfer(ResultSet r) throws SQLException {
        return new Transfer(r.getLong(1), r.getLong(2), r.getLong(3), r.getLong(4), r.getString(5), r.getString(6));
    }

    private static int update(Connection c, String sql, long... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setLong(i + 1, args[i]);
            return ps.executeUpdate();
        }
    }
}
