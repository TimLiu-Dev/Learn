import java.util.Objects;
import java.util.regex.Pattern;

public class Practice {
    /** "12.05" -> 1205; null if the text isn't a plain amount with at most two decimals. */
    static Long parseCents(String text) {
        // In a Java-only codebase BigDecimal is fine; this mirrors the common-code version.
        throw new UnsupportedOperationException("TODO: sign, whole part, optional '.' plus one or two digits");
    }

    // CHECKS
    public static void main(String[] args) {
        check("12", 1200L, () -> parseCents("12"));
        check("12.05", 1205L, () -> parseCents("12.05"));
        check("0.07", 7L, () -> parseCents("0.07"));
        check("12.5 is 1250", 1250L, () -> parseCents("12.5"));
        check("-0.50", -50L, () -> parseCents("-0.50"));
        for (String bad : new String[] {"", "abc", "12.", ".5", "12.345", "1,50", "--1", " 12"}) {
            check("rejects '" + bad + "'", null, () -> parseCents(bad));
        }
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
