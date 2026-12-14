import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    // A G-Counter is a map from replica to count; merge takes the entry-wise maximum.
    static Map<String, Long> merge(Map<String, Long> a, Map<String, Long> b) {
        Map<String, Long> out = new TreeMap<>(a);
        b.forEach((k, v) -> out.merge(k, v, Math::max));
        return out;
    }

    static Map<String, Long> incrementDelta(Map<String, Long> state, String replica) {
        return Map.of(replica, state.getOrDefault(replica, 0L) + 1);
    }

    static Map<String, Long> deltaSince(Map<String, Long> state, Map<String, Long> acked) {
        Map<String, Long> out = new TreeMap<>();
        state.forEach((k, v) -> { if (v > acked.getOrDefault(k, 0L)) out.put(k, v); });
        return out;
    }

    // CHECKS
    public static void main(String[] args) {
        check("the delta of an increment holds only the new entry", List.of(Map.of("A", 4L), Map.of("C", 1L)), () -> List.of(
            incrementDelta(Map.of("A", 3L, "B", 9L), "A"), incrementDelta(Map.of("A", 3L), "C")));
        check("applying your own delta is the same as incrementing", Map.of("A", 4L, "B", 9L), () -> {
            Map<String, Long> s = Map.of("A", 3L, "B", 9L);
            return merge(s, incrementDelta(s, "A"));
        });
        check("deltas that arrive out of order and twice still converge", true, () -> {
            Map<String, Long> a = Map.of();
            List<Map<String, Long>> deltas = new ArrayList<>();
            for (int i = 0; i < 3; i++) { Map<String, Long> d = incrementDelta(a, "A"); a = merge(a, d); deltas.add(d); }
            Map<String, Long> b = Map.of();
            for (Map<String, Long> d : List.of(deltas.get(2), deltas.get(0), deltas.get(2), deltas.get(1))) b = merge(b, d);
            return a.equals(b);
        });
        check("deltaSince sends only what the peer has not acknowledged", List.of(Map.of("A", 5L, "C", 7L), Map.of()), () -> {
            Map<String, Long> state = Map.of("A", 5L, "B", 2L, "C", 7L);
            return List.of(deltaSince(state, Map.of("A", 3L, "B", 2L)), deltaSince(state, state));
        });
        check("catching up with a delta equals merging the whole state", true, () -> {
            Map<String, Long> mine = Map.of("A", 5L, "B", 2L), peer = Map.of("A", 3L, "B", 2L, "C", 1L);
            return merge(peer, mine).equals(merge(peer, deltaSince(mine, peer)));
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
