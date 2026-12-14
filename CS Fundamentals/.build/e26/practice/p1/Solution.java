import java.util.*;

public class Practice {
    static int partitionFor(String key, int partitions) {
        return Math.floorMod(key.hashCode(), partitions);   // floorMod is never negative for a positive divisor
    }

    static Map<String, List<Integer>> assign(int partitions, List<String> members) {
        List<String> ms = new ArrayList<>(members);
        Collections.sort(ms);
        Map<String, List<Integer>> out = new LinkedHashMap<>();
        for (String m : ms) out.put(m, new ArrayList<>());
        for (int p = 0; p < partitions; p++) out.get(ms.get(p % ms.size())).add(p);
        return out;
    }

    // CHECKS
    public static void main(String[] args) {
        check("the same key always lands in the same partition", Math.floorMod("ana".hashCode(), 3), () -> partitionFor("ana", 3));
        check("negative hash codes still give a valid partition", true, () -> {
            for (String key : List.of("polygenelubricants", "zzzzzzzz", "ana", "")) {
                int p = partitionFor(key, 3);
                if (p < 0 || p >= 3) return false;
            }
            return true;
        });
        check("partitions go round-robin over sorted members", Map.of("c1", List.of(0, 2), "c2", List.of(1)), () -> assign(3, List.of("c2", "c1")));
        check("a member with nothing to do still appears", Map.of("a", List.of(0), "b", List.of(1), "c", List.of()), () -> assign(2, List.of("c", "b", "a")));
        check("every partition has exactly one owner", List.of(0, 1, 2, 3, 4, 5, 6), () -> {
            List<Integer> owned = new ArrayList<>();
            assign(7, List.of("x", "y", "z")).values().forEach(owned::addAll);
            Collections.sort(owned);
            return owned;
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
