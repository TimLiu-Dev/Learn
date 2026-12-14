import java.util.*;

public class Practice {
    record Rep(int id, String version, boolean ready) {}

    static String nextAction(int want, String version, List<Rep> replicas) {
        throw new UnsupportedOperationException("TODO: split replicas into current (this version) and old, then apply the rules in order");
    }

    // CHECKS
    public static void main(String[] args) {
        check("too few replicas means start one", "start", () -> nextAction(3, "v1", List.of(new Rep(1, "v1", true))));
        check("too many replicas stops a not-ready one first", "stop r2",
            () -> nextAction(1, "v1", List.of(new Rep(1, "v1", true), new Rep(2, "v1", false))));
        check("an update starts with one extra new replica", "start",
            () -> nextAction(2, "v2", List.of(new Rep(1, "v1", true), new Rep(2, "v1", true))));
        check("while the new replica warms up, nothing old is stopped", "wait",
            () -> nextAction(2, "v2", List.of(new Rep(1, "v1", true), new Rep(2, "v1", true), new Rep(3, "v2", false))));
        check("once it is ready, one old replica goes", "stop r1",
            () -> nextAction(2, "v2", List.of(new Rep(1, "v1", true), new Rep(2, "v1", true), new Rep(3, "v2", true))));
        check("when enough new ones are ready, the rest of the old ones go", "stop r2",
            () -> nextAction(2, "v2", List.of(new Rep(2, "v1", true), new Rep(3, "v2", true), new Rep(4, "v2", true))));
        check("a version that never becomes ready never removes the old ones", "wait",
            () -> nextAction(2, "bad", List.of(new Rep(3, "v2", true), new Rep(4, "v2", true), new Rep(5, "bad", false))));
        check("nothing to do in the steady state", "wait", () -> nextAction(2, "v2", List.of(new Rep(3, "v2", true), new Rep(4, "v2", true))));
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
