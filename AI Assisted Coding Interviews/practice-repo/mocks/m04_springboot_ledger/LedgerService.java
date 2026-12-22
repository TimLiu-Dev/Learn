import java.util.HashMap;
import java.util.Map;

/**
 * M04 Starter — intentionally missing idempotency key check & payload conflict check!
 * Fix so duplicate retries debit only once and total balance stays conserved.
 */
public class LedgerService {
    public record TransferRequest(String tenantId, String idempotencyKey, String from, String to, long amountCents) {}
    public record TransferResult(boolean ok, boolean replayed, String reason) {}

    private final Map<String, Long> balances = new HashMap<>();

    public void seedAccount(String id, long balanceCents) {
        balances.put(id, balanceCents);
    }

    public long balanceOf(String id) {
        return balances.getOrDefault(id, 0L);
    }

    public long totalSystemBalance() {
        return balances.values().stream().mapToLong(Long::longValue).sum();
    }

    public TransferResult transfer(TransferRequest req) {
        // BUG: ignores idempotencyKey — every retry double-charges!
        long fromBal = balanceOf(req.from());
        if (fromBal < req.amountCents()) {
            return new TransferResult(false, false, "insufficient");
        }
        balances.put(req.from(), fromBal - req.amountCents());
        balances.put(req.to(), balanceOf(req.to()) + req.amountCents());
        return new TransferResult(true, false, "ok");
    }
}
