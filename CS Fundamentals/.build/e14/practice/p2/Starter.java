import java.util.List;
import java.util.Objects;

public class Practice {
    static String timeoutHeader(long deadlineMs, long nowMs) {
        throw new UnsupportedOperationException("TODO: remaining = deadline - now; null if <= 0; finest unit whose value fits in 8 digits");
    }

    static long parseTimeout(String value) {
        throw new UnsupportedOperationException("TODO: split digits from the unit letter; validate; convert to nanoseconds");
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("milliseconds", "250m", () -> timeoutHeader(1_250, 1_000));
        check("deadline passed", null, () -> timeoutHeader(1_000, 1_200));
        check("exactly at the deadline", null, () -> timeoutHeader(1_000, 1_000));
        check("coarser unit, rounded down", "123456S", () -> timeoutHeader(123_456_789, 0));
        check("8 digits still fit", "99999999m", () -> timeoutHeader(99_999_999, 0));
        check("every unit parses", List.of(3_600_000_000_000L, 120_000_000_000L, 1_000_000_000L, 500_000_000L, 1_500_000L, 7L),
                () -> List.of(parseTimeout("1H"), parseTimeout("2M"), parseTimeout("1S"), parseTimeout("500m"), parseTimeout("1500u"), parseTimeout("7n")));
        check("9 digits rejected", "rejected", () -> rejects("123456789m"));
        check("bad unit rejected", "rejected", () -> rejects("10x"));
        check("no digits rejected", "rejected", () -> rejects("S"));
    }

    static String rejects(String value) {
        try { parseTimeout(value); return "accepted"; } catch (IllegalArgumentException e) { return "rejected"; }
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
