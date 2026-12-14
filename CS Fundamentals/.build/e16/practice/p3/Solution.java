import java.util.*;

public class Practice {
    // Journal records (OSTEP ch. 42 calls them TxB, the logged blocks, and TxE).
    sealed interface Rec permits Begin, Write, Commit {}
    record Begin(int tx) implements Rec {}
    record Write(int tx, String block, String value) implements Rec {}
    record Commit(int tx) implements Rec {}

    static Map<String, String> recover(Map<String, String> disk, List<Rec> journal) {
        Set<Integer> committed = new HashSet<>();
        for (Rec r : journal) if (r instanceof Commit c) committed.add(c.tx());
        Map<String, String> result = new HashMap<>(disk);
        for (Rec r : journal) {
            if (r instanceof Write w && committed.contains(w.tx())) result.put(w.block(), w.value());   // redo, in log order
        }
        return result;
    }

    // CHECKS
    public static void main(String[] args) {
        Map<String, String> disk = Map.of("inode", "v1", "bitmap", "v1", "superblock", "ok");
        check("a committed transaction is replayed", Map.of("inode", "v2", "bitmap", "v2", "superblock", "ok"),
            () -> recover(disk, List.of(new Begin(1), new Write(1, "inode", "v2"), new Write(1, "bitmap", "v2"), new Commit(1))));
        check("a transaction torn by the crash is ignored", disk,
            () -> recover(disk, List.of(new Begin(1), new Write(1, "inode", "v2"))));
        List<Rec> mixed = List.of(new Begin(1), new Write(1, "inode", "v2"), new Commit(1), new Begin(2), new Write(2, "bitmap", "v3"));
        check("only committed transactions count", Map.of("inode", "v2", "bitmap", "v1", "superblock", "ok"), () -> recover(disk, mixed));
        check("a later transaction wins", "v3", () -> recover(disk, List.of(new Begin(1), new Write(1, "inode", "v2"), new Commit(1),
            new Begin(2), new Write(2, "inode", "v3"), new Commit(2))).get("inode"));
        check("recovering twice gives the same disk", recover(disk, mixed), () -> recover(recover(disk, mixed), mixed));
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
