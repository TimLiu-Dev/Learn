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
        throw new UnsupportedOperationException("TODO: move the money");
    }
}
