package payvault;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercise 2 - Lessons 28 and 29. In ONE transaction:
 * 1. lock both account rows in a fixed order, so that A to B and B to A cannot deadlock
 * 2. AccountNotFound if one is missing, InsufficientFunds if the balance is too low
 * 3. update both balances and write two ledger rows that add up to zero
 * 4. write an outbox row with the transferId as event_id
 */
@Service
public class Ledger {
    private final JdbcClient db;

    public Ledger(JdbcClient db) { this.db = db; }

    @Transactional
    public void transfer(String transferId, TransferCommand cmd) {
        var locked = db.sql("select id, balance_cents from accounts where id in (:a, :b) order by id for update")
                .param("a", cmd.from()).param("b", cmd.to())
                .query((rs, n) -> new Account(rs.getString("id"), rs.getLong("balance_cents"))).list();
        if (locked.size() != 2) throw new Errors.AccountNotFound();

        var from = locked.stream().filter(a -> a.id().equals(cmd.from())).findFirst().orElseThrow();
        if (from.balanceCents() < cmd.cents()) throw new Errors.InsufficientFunds();

        post(transferId, cmd.from(), -cmd.cents());
        post(transferId, cmd.to(), cmd.cents());
        db.sql("insert into outbox (event_id, payload) values (?, ?)")
                .params(transferId, cmd.from() + "," + cmd.to() + "," + cmd.cents()).update();
    }

    private record Account(String id, long balanceCents) {}

    private void post(String transferId, String account, long delta) {
        db.sql("update accounts set balance_cents = balance_cents + ? where id = ?").params(delta, account).update();
        db.sql("insert into ledger_entries (transfer_id, account_id, delta_cents) values (?, ?, ?)")
                .params(transferId, account, delta).update();
    }
}
