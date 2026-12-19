import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Practice {
    record Op(String dest, List<String> srcs, int latency) {}

    static int dataflowCycles(List<Op> prog) {
        throw new UnsupportedOperationException("TODO: start = latest ready time of the srcs; return the max finish");
    }

    static int inOrderCycles(List<Op> prog) {
        throw new UnsupportedOperationException("TODO: also start at least one cycle after the previous op");
    }

    // CHECKS
    static List<Op> chain(int n) { List<Op> p = new ArrayList<>(); for (int i = 0; i < n; i++) p.add(new Op("s", List.of("s", "a" + i), 3)); return p; }
    static List<Op> fourChains(int n) {
        List<Op> p = new ArrayList<>();
        for (int i = 0; i < n; i++) p.add(new Op("s" + i % 4, List.of("s" + i % 4, "a" + i), 3));
        p.add(new Op("t0", List.of("s0", "s1"), 3)); p.add(new Op("t1", List.of("s2", "s3"), 3)); p.add(new Op("s", List.of("t0", "t1"), 3));
        return p;
    }

    public static void main(String[] args) {
        check("one chain", "24 24", () -> dataflowCycles(chain(8)) + " " + inOrderCycles(chain(8)));
        check("four chains, dataflow", 12, () -> dataflowCycles(fourChains(8)));
        check("four chains, in order", 16, () -> inOrderCycles(fourChains(8)));
        check("independent ops", "4 5", () -> {
            List<Op> p = List.of(new Op("a", List.of(), 4), new Op("b", List.of(), 4), new Op("c", List.of(), 1));
            return dataflowCycles(p) + " " + inOrderCycles(p);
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
