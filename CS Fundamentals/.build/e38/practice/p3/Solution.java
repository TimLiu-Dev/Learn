import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Practice {
    record Op(String dest, List<String> srcs, int latency) {}

    static int dataflowCycles(List<Op> prog) { return cycles(prog, false); }

    static int inOrderCycles(List<Op> prog) { return cycles(prog, true); }

    static int cycles(List<Op> prog, boolean inOrder) {
        Map<String, Integer> ready = new HashMap<>();     // register -> cycle its value is ready
        int last = 0, prevStart = -1;
        for (Op op : prog) {
            int start = inOrder ? prevStart + 1 : 0;
            for (String s : op.srcs()) start = Math.max(start, ready.getOrDefault(s, 0));
            ready.put(op.dest(), start + op.latency());
            last = Math.max(last, start + op.latency());
            prevStart = start;
        }
        return last;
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
