import java.util.*;

/**
 * LedgerFlow Capstone Core — Tenant-isolated Java primary implementation (zero external deps).
 * Accounts and idempotency keys are strictly scoped by (tenantId, accountId) to prevent IDOR leaks.
 */
public class LedgerCore {
    public record AccountKey(String tenantId, String accountId) {}
    public record TransferCommand(String tenantId, String idempotencyKey, String fromAccount, String toAccount, long amountCents) {}
    public record TransferResult(boolean ok, boolean replayed, String reason, long amountCents) {}
    public record LedgerEntry(String entryId, String tenantId, String accountId, long deltaCents, String txKey) {}
    public record OutboxEvent(String eventId, String tenantId, String type, String txKey, long amountCents) {}

    private record StoredTx(TransferCommand cmd, TransferResult result) {}

    private final Map<AccountKey, Long> balances = new HashMap<>();
    private final Map<String, Map<String, StoredTx>> idempotencyStore = new HashMap<>();
    private final List<LedgerEntry> entries = new ArrayList<>();
    private final List<OutboxEvent> outbox = new ArrayList<>();

    public synchronized void seedAccount(String tenantId, String accountId, long initialCents) {
        if (isBlank(tenantId) || isBlank(accountId) || initialCents < 0) {
            throw new IllegalArgumentException("Invalid tenant, account, or negative seed balance");
        }
        balances.put(new AccountKey(tenantId, accountId), initialCents);
    }

    public synchronized long balanceOf(String tenantId, String accountId) {
        AccountKey key = new AccountKey(tenantId, accountId);
        if (!balances.containsKey(key)) {
            throw new NoSuchElementException("Account not found in tenant scope: " + accountId);
        }
        return balances.get(key);
    }

    public synchronized long totalTenantBalance(String tenantId) {
        return balances.entrySet().stream()
                .filter(e -> e.getKey().tenantId().equals(tenantId))
                .mapToLong(Map.Entry::getValue)
                .sum();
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

        AccountKey fromKey = new AccountKey(cmd.tenantId(), cmd.fromAccount());
        AccountKey toKey = new AccountKey(cmd.tenantId(), cmd.toAccount());
        if (!balances.containsKey(fromKey) || !balances.containsKey(toKey)) {
            throw new NoSuchElementException("Cross-tenant or unknown account blocked for tenant " + cmd.tenantId());
        }

        Map<String, StoredTx> tenantMap = idempotencyStore.computeIfAbsent(cmd.tenantId(), k -> new HashMap<>());
        if (tenantMap.containsKey(cmd.idempotencyKey())) {
            StoredTx prev = tenantMap.get(cmd.idempotencyKey());
            if (!prev.cmd().equals(cmd)) {
                throw new IllegalStateException("Conflict: idempotency key reused with different payload");
            }
            return new TransferResult(prev.result().ok(), true, prev.result().reason(), prev.result().amountCents());
        }

        long fromBal = balances.get(fromKey);
        TransferResult res;
        if (fromBal < cmd.amountCents()) {
            res = new TransferResult(false, false, "insufficient", cmd.amountCents());
        } else {
            balances.put(fromKey, fromBal - cmd.amountCents());
            balances.put(toKey, balances.get(toKey) + cmd.amountCents());
            entries.add(new LedgerEntry(UUID.randomUUID().toString(), cmd.tenantId(), cmd.fromAccount(), -cmd.amountCents(), cmd.idempotencyKey()));
            entries.add(new LedgerEntry(UUID.randomUUID().toString(), cmd.tenantId(), cmd.toAccount(), cmd.amountCents(), cmd.idempotencyKey()));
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
