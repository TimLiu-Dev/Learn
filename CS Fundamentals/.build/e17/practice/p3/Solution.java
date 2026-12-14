import java.util.*;

public class Practice {
    static class ProbeTracker {
        private final int failureThreshold, successThreshold;
        boolean healthy = false;
        private int successes = 0, failures = 0;        // consecutive runs
        ProbeTracker(int failureThreshold, int successThreshold) {
            this.failureThreshold = failureThreshold; this.successThreshold = successThreshold;
        }

        boolean record(boolean ok) {
            if (ok) { successes++; failures = 0; } else { failures++; successes = 0; }
            if (!healthy && successes >= successThreshold) healthy = true;
            if (healthy && failures >= failureThreshold) healthy = false;
            return healthy;
        }
    }

    static String run(ProbeTracker t, String results) {
        StringBuilder sb = new StringBuilder();
        for (char c : results.toCharArray()) sb.append(t.record(c == '+') ? 'H' : '.');
        return sb.toString();
    }

    // CHECKS
    public static void main(String[] args) {
        check("starts unhealthy, and one success is enough by default", ".H", () -> run(new ProbeTracker(3, 1), "-+"));
        check("three failures in a row are needed to turn unhealthy", "HHH.", () -> run(new ProbeTracker(3, 1), "+---"));
        check("a success in between resets the failure run", "HHHHHH", () -> run(new ProbeTracker(3, 1), "+--+--"));
        check("successThreshold 2 needs two successes in a row to come back", ".....", () -> run(new ProbeTracker(1, 2), "+-+-+"));
        check("a flapping replica stays out with successThreshold 2", ".H..H", () -> run(new ProbeTracker(1, 2), "++-++"));
        check("failureThreshold 1 reacts to the first failure", "H.", () -> run(new ProbeTracker(1, 1), "+-"));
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
