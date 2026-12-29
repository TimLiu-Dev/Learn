public class LedgerMockTest {
    public static void main(String[] args) {
        LedgerService svc = new LedgerService();
        svc.seedAccount("alice", 1000);
        svc.seedAccount("bob", 500);
        long initialTotal = svc.totalSystemBalance();
        int passed = 0, failed = 0;

        var req = new LedgerService.TransferRequest("t1", "idem-1", "alice", "bob", 300);
        var r1 = svc.transfer(req);
        var r2 = svc.transfer(req); // duplicate retry!

        if (r1.ok() && !r1.replayed() && r2.replayed() && svc.balanceOf("alice") == 700) {
            passed++;
            System.out.println("PASS: idempotent retry debited only once");
        } else {
            failed++;
            System.out.println("FAIL: retry double-charged! alice=" + svc.balanceOf("alice") + ", r2.replayed=" + r2.replayed());
        }

        if (svc.totalSystemBalance() == initialTotal) {
            passed++;
            System.out.println("PASS: money conservation holds");
        } else {
            failed++;
            System.out.println("FAIL: conservation violated!");
        }

        System.out.printf("Summary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }
}
