import java.util.*;

/**
 * LedgerFlow Capstone Core — Java primary implementation (zero external dependencies).
 * Wrap this domain core inside Spring Boot @RestController + @Transactional Postgres + Outbox.
 */
public class LedgerCore {
    public record TransferCommand(String tenantId, String idempotencyKey, String fromAccount, String toAccount, long amountCents) {}
    public record TransferResult(boolean ok, boolean replayed, String reason, long amountCents) {}
    public record LedgerEntry(String entryId, String tenantId, String accountId, long deltaCents, String txKey) {}
    public record OutboxEvent(String eventId, String tenantId, String type, String txKey, long amountCents) {}

    private record StoredTx(TransferCommand cmd, TransferResult result) {}

    private final Map<String, Long> balances = new HashMap<>();
    private final Map<String, Map<String, StoredTx>> idempotencyStore = new HashMap<>();
    private final List<LedgerEntry> entries = new ArrayList<>();
    private final List<OutboxEvent> outbox = new ArrayList<>();

    public synchronized void seedAccount(String accountId, long initialCents) {
        if (initialCents < 0) throw new IllegalArgumentException("Negative seed balance");
        balances.put(accountId, initialCents);
    }

    public synchronized long balanceOf(String accountId) {
        return balances.getOrDefault(accountId, 0L);
    }

    public synchronized long totalBalance() {
        return balances.values().stream().mapToLong(Long::longValue).sum();
    }

    public synchronized long netLedgerSum() {
        return entries.stream().mapToLong(LedgerEntry::deltaCents).sum();
    }

    public synchronized List<OutboxEvent> outboxEvents() {
        return List.copyOf(outbox);
    }

    public synchronized TransferResult transfer(TransferCommand cmd) {
        if (cmd == null || isBlank(cmd.tenantId()) || isBlank(cmd.idempotencyKey())
                || isBlank(cmd.fromAccount()) || isBlank(cmd.toAccount())
                || cmd.fromAccount().equals(cmd.toAccount()) || cmd.amountCents() <= 0) {
            throw new IllegalArgumentException("Invalid transfer command");
        }

        Map<String, StoredTx> tenantMap = idempotencyStore.computeIfAbsent(cmd.tenantId(), k -> new HashMap<>());
        if (tenantMap.containsKey(cmd.idempotencyKey())) {
            StoredTx prev = tenantMap.get(cmd.idempotencyKey());
            if (!prev.cmd().equals(cmd)) {
                throw new IllegalStateException("Conflict: idempotency key reused with different payload");
            }
            return new TransferResult(prev.result().ok(), true, prev.result().reason(), prev.result().amountCents());
        }

        long fromBal = balanceOf(cmd.fromAccount());
        TransferResult res;
        if (fromBal < cmd.amountCents()) {
            res = new TransferResult(false, false, "insufficient", cmd.amountCents());
        } else {
            balances.put(cmd.fromAccount(), fromBal - cmd.amountCents());
            balances.put(cmd.toAccount(), balanceOf(cmd.toAccount()) + cmd.amountCents());
            // Immutable double-entry records: debit (-amount) + credit (+amount) ALWAYS sum to 0!
            entries.add(new LedgerEntry(UUID.randomUUID().toString(), cmd.tenantId(), cmd.fromAccount(), -cmd.amountCents(), cmd.idempotencyKey()));
            entries.add(new LedgerEntry(UUID.randomUUID().toString(), cmd.tenantId(), cmd.toAccount(), cmd.amountCents(), cmd.idempotencyKey()));
            // Transactional outbox record written in same atomic boundary!
            outbox.add(new OutboxEvent(UUID.randomUUID().toString(), cmd.tenantId(), "transfer.completed", cmd.idempotencyKey(), cmd.amountCents()));
            res = new TransferResult(true, false, "ok", cmd.amountCents());
        }

        tenantMap.put(cmd.idempotencyKey(), new StoredTx(cmd, res));
        return res;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
