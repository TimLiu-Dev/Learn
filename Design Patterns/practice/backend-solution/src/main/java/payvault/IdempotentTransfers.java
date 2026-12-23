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
        access.requireOwner(user, cmd.from());
        String request = cmd.toString(); // short enough to store as it is; hash larger bodies
        String transferId = UUID.randomUUID().toString();

        // A second request with this key waits here until the first transaction has ended
        boolean claimed = db.sql("""
                insert into idempotency_keys (owner, key, request_hash, transfer_id) values (?, ?, ?, ?)
                on conflict do nothing""").params(user, key, request, transferId).update() == 1;
        if (claimed) {
            ledger.transfer(transferId, cmd); // if this fails, the claim is rolled back as well
            return transferId;
        }
        return db.sql("select transfer_id from idempotency_keys where owner = ? and key = ? and request_hash = ?")
                .params(user, key, request).query(String.class).optional()
                .orElseThrow(Errors.KeyReused::new);
    }
}
