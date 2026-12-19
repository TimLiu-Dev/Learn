import java.util.*;

public class UndoOrder {
    record Update(int tx, String key, int before, int after) {}

    public static void main(String[] args) {
        // T2 never committed, and both its writes reached the disk (steal).
        List<Update> log = List.of(new Update(2, "a", 0, 1), new Update(2, "a", 1, 2));
        Map<String, Integer> disk = new HashMap<>(Map.of("a", 2));
        for (Update u : log) disk.put(u.key(), u.before());     // "undo" the loser
        System.out.println("a=" + disk.get("a"));
    }
}
