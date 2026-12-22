import java.util.Random;

public class LedgerCoreTest {
    public static void main(String[] args) {
        LedgerCore core = new LedgerCore();
        core.seedAccount("acct_a", 10_000);
        core.seedAccount("acct_b", 5_000);
        core.seedAccount("acct_c", 0);
        long initialTotal = core.totalBalance();

        // 1. Idempotency + single outbox event
        var cmd = new LedgerCore.TransferCommand("t1", "key-1", "acct_a", "acct_b", 2_500);
        var r1 = core.transfer(cmd);
        var r2 = core.transfer(cmd);
        assertTrue(r1.ok() && !r1.replayed(), "First transfer must succeed non-replayed");
        assertTrue(r2.ok() && r2.replayed(), "Second transfer must replay");
        assertEq(core.balanceOf("acct_a"), 7_500, "acct_a debited once");
        assertEq(core.outboxEvents().size(), 1, "Single outbox event emitted");

        // 2. Payload conflict rejected
        boolean threwConflict = false;
        try {
            core.transfer(new LedgerCore.TransferCommand("t1", "key-1", "acct_a", "acct_b", 9_999));
        } catch (IllegalStateException ex) {
            threwConflict = ex.getMessage().toLowerCase().contains("conflict");
        }
        assertTrue(threwConflict, "Reused idempotency key with mutated payload must throw conflict");

        // 3. Seeded randomized transfer storm conservation property
        String[] accts = {"acct_a", "acct_b", "acct_c"};
        Random rng = new Random(42);
        for (int i = 0; i < 500; i++) {
            String from = accts[rng.nextInt(accts.length)];
            String to = accts[rng.nextInt(accts.length)];
            if (from.equals(to)) continue;
            long amt = 1 + rng.nextInt(1000);
            String key = "fuzz-" + (rng.nextInt(250)); // intentional high retry rate!
            try {
                core.transfer(new LedgerCore.TransferCommand("t1", key, from, to, amt));
            } catch (IllegalStateException ignored) {
                // Expected when fuzzed retry collides with a different payload
            }
            assertEq(core.totalBalance(), initialTotal, "Conservation violated at step " + i);
            assertEq(core.netLedgerSum(), 0L, "Double-entry ledger sum must ALWAYS be 0");
        }

        System.out.println("ALL LedgerCoreTest CHECKS PASSED! (500 seeded fuzz ops, zero drift, outbox=" + core.outboxEvents().size() + ")");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
    }

    private static void assertEq(long actual, long expected, String msg) {
        if (actual != expected) throw new AssertionError("FAIL: " + msg + " expected=" + expected + " actual=" + actual);
    }
}
