import java.util.*;

public class Practice {
    sealed interface Rec permits Update, Commit { int tx(); }
    record Update(int tx, String key, int before, int after) implements Rec {}
    record Commit(int tx) implements Rec {}

    static Map<String, Integer> recover(Map<String, Integer> disk, List<Rec> log) {
        Map<String, Integer> d = new HashMap<>(disk);
        Set<Integer> winners = new HashSet<>();
        List<Update> updates = new ArrayList<>();
        for (Rec r : log) {
            if (r instanceof Commit c) winners.add(c.tx());
            if (r instanceof Update u) updates.add(u);
        }
        for (Update u : updates) d.put(u.key(), u.after());                      // redo: repeat history
        for (int i = updates.size() - 1; i >= 0; i--) {                          // undo: newest first
            Update u = updates.get(i);
            if (!winners.contains(u.tx())) d.put(u.key(), u.before());
        }
        return d;
    }

    // CHECKS
    public static void main(String[] args) {
        check("a committed write that never reached the disk is redone", Map.of("a", 10),
            () -> recover(Map.of("a", 0), List.of(new Update(1, "a", 0, 10), new Commit(1))));
        check("a stolen page from a loser is undone", Map.of("b", 0),
            () -> recover(Map.of("b", 20), List.of(new Update(2, "b", 0, 20))));
        check("a loser that wrote one key twice goes back to the very first value", Map.of("a", 0),
            () -> recover(Map.of("a", 2), List.of(new Update(2, "a", 0, 1), new Update(2, "a", 1, 2))));
        check("winners and losers in one log", Map.of("a", 10, "b", 0, "c", 30), () -> recover(
            Map.of("a", 15, "b", 0, "c", 0),
            List.of(new Update(1, "a", 0, 10), new Update(2, "b", 0, 20), new Commit(1), new Update(2, "a", 10, 15),
                    new Update(3, "c", 0, 30), new Commit(3))));
        check("recovering twice gives the same answer", "true", () -> {
            List<Rec> log = List.of(new Update(1, "a", 0, 10), new Commit(1), new Update(2, "a", 10, 11));
            Map<String, Integer> once = recover(Map.of("a", 11), log);
            return String.valueOf(once.equals(recover(once, log)));
        });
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
