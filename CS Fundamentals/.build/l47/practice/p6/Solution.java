import java.util.*;

public class Practice {
    record Slice(String name, double hours, List<String> needs) {
        Slice(String name, double hours) { this(name, hours, List.of()); }
    }

    static List<String> plan(List<Slice> slices, double maxHours) {
        Set<String> names = new HashSet<>();
        for (Slice s : slices) names.add(s.name());
        for (Slice s : slices) {
            if (s.hours() > maxHours) throw new IllegalArgumentException("split: " + s.name());
            for (String need : s.needs())
                if (!names.contains(need)) throw new IllegalArgumentException("unknown: " + need);
        }
        Set<String> done = new LinkedHashSet<>();
        while (done.size() < slices.size()) {
            Slice next = null;
            for (Slice s : slices)
                if (!done.contains(s.name()) && done.containsAll(s.needs())) { next = s; break; }
            if (next == null) throw new IllegalArgumentException("cycle");
            done.add(next.name());
        }
        return new ArrayList<>(done);
    }

    // CHECKS
    static final List<Slice> PORT = List.of(
        new Slice("controller", 3.0, List.of("wiring")),
        new Slice("wiring", 2.0),
        new Slice("test", 2.0, List.of("controller", "problem details")),
        new Slice("problem details", 1.0, List.of("controller")));

    static String error(List<Slice> slices) {
        try {
            plan(slices, 8.0);
            return "no exception";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    public static void main(String[] args) {
        check("every slice comes after what it needs", List.of("wiring", "controller", "problem details", "test"), () -> plan(PORT, 8.0));
        check("independent slices keep their listed order", List.of("b", "a", "c"),
            () -> plan(List.of(new Slice("b", 1.0), new Slice("a", 1.0), new Slice("c", 1.0)), 8.0));
        List<Slice> big = new ArrayList<>(PORT);
        big.add(new Slice("whole port", 12.0));
        check("a slice bigger than a day must be split", "split: whole port", () -> error(big));
        check("an unknown need is refused", "unknown: ghost", () -> error(List.of(new Slice("a", 1.0, List.of("ghost")))));
        check("a cycle is refused", "cycle",
            () -> error(List.of(new Slice("a", 1.0, List.of("b")), new Slice("b", 1.0, List.of("a")))));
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
