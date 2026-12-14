import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    enum Signal { ACKED_ALL, DUP_ACKS, TIMEOUT }

    record Cc(int cwnd, int ssthresh) {}

    static Cc step(Cc s, Signal signal) {
        throw new UnsupportedOperationException("TODO: one round trip of Reno");
    }

    static List<Integer> trace(List<Signal> signals) {
        throw new UnsupportedOperationException("TODO: start at new Cc(1, 64); the cwnd after each signal");
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("slow start doubles", new Cc(8, 64), () -> step(new Cc(4, 64), Signal.ACKED_ALL));
        check("slow start stops at ssthresh", new Cc(12, 12), () -> step(new Cc(8, 12), Signal.ACKED_ALL));
        check("avoidance adds one", new Cc(13, 12), () -> step(new Cc(12, 12), Signal.ACKED_ALL));
        check("dup ACKs halve", new Cc(10, 10), () -> step(new Cc(20, 64), Signal.DUP_ACKS));
        check("ssthresh floor is 2", new Cc(2, 2), () -> step(new Cc(3, 64), Signal.DUP_ACKS));
        check("timeout restarts from 1", new Cc(1, 10), () -> step(new Cc(20, 64), Signal.TIMEOUT));
        Signal a = Signal.ACKED_ALL;
        check("trace shows the sawtooth", List.of(2, 4, 8, 4, 5, 6, 1, 2, 3, 4),
                () -> trace(List.of(a, a, a, Signal.DUP_ACKS, a, a, Signal.TIMEOUT, a, a, a)));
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
