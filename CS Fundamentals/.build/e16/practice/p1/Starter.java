import java.util.*;

public class Practice {
    // Every job arrives at t = 0. Job i needs lengths.get(i) ticks of CPU (always at least 1).
    record RrResult(List<Integer> response, List<Integer> turnaround) {}

    static RrResult roundRobin(List<Integer> lengths, int quantum) {
        throw new UnsupportedOperationException("TODO: give jobs turns of at most quantum ticks, with an ArrayDeque of job indexes");
    }

    // CHECKS
    public static void main(String[] args) {
        check("three equal jobs: response", List.of(0, 1, 2), () -> roundRobin(List.of(5, 5, 5), 1).response());
        check("three equal jobs: turnaround", List.of(13, 14, 15), () -> roundRobin(List.of(5, 5, 5), 1).turnaround());
        check("OSTEP homework question 3", List.of(298, 499, 600), () -> roundRobin(List.of(100, 200, 300), 1).turnaround());
        check("a quantum longer than every job is just FIFO", List.of(0, 4, 5), () -> roundRobin(List.of(4, 1, 2), 10).response());
        check("a job that finishes mid-slice gives the CPU back early", List.of(4, 3), () -> roundRobin(List.of(3, 1), 2).turnaround());
        check("a single job runs straight through", List.of(7), () -> roundRobin(List.of(7), 3).turnaround());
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
