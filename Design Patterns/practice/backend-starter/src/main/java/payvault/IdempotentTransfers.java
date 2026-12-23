package payvault;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercise 4 - Lesson 29. Returns the transferId; the same key and request always return the same one.
 * 1. access.requireOwner(...)
 * 2. claim (owner, key) with INSERT ... ON CONFLICT DO NOTHING, never check first and insert later
 * 3. claimed: run ledger.transfer(...) and store the transferId on the key
 * 4. not claimed: same request -> return the stored transferId; different request -> KeyReused
 */
@Service
public class IdempotentTransfers {
    private final JdbcClient db;
    private final Ledger ledger;
    private final AccountAccess access;

    public IdempotentTransfers(JdbcClient db, Ledger ledger, AccountAccess access) {
        this.db = db;
        this.ledger = ledger;
        this.access = access;
    }

    @Transactional
    public String handle(String user, String key, TransferCommand cmd) {
        throw new UnsupportedOperationException("TODO: claim first");
    }
}
