import java.util.*;

public class Practice {
    record Rep(int id, String version, boolean ready) {}

    static String nextAction(int want, String version, List<Rep> replicas) {
        List<Rep> current = replicas.stream().filter(r -> r.version().equals(version)).toList();
        List<Rep> old = replicas.stream().filter(r -> !r.version().equals(version)).toList();
        Comparator<Rep> notReadyFirst = Comparator.comparingInt(r -> r.ready() ? 1 : 0);
        if (old.isEmpty()) {
            if (current.size() < want) return "start";
            if (current.size() > want) return "stop r" + Collections.min(current, notReadyFirst).id();
            return "wait";
        }
        Rep victim = Collections.min(old, notReadyFirst);
        long readyNew = current.stream().filter(Rep::ready).count();
        long readyOld = old.stream().filter(Rep::ready).count();
        if (readyNew >= want) return "stop r" + victim.id();                         // new ones carry the load
        if (readyOld + readyNew - (victim.ready() ? 1 : 0) >= want) return "stop r" + victim.id();
        if (replicas.size() <= want && current.stream().allMatch(Rep::ready)) return "start";   // surge by one
        return "wait";                                                                // a new one is still warming up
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
