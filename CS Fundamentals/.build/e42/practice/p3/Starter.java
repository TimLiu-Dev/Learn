import java.util.Arrays;
import java.util.Objects;

public class Practice {
    static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }

    // Smallest r > 0 with a^r mod n == 1 (assumes gcd(a, n) == 1).
    static int period(int a, int n) {
        throw new UnsupportedOperationException("TODO: multiply by a mod n until you get back to 1");
    }

    // The two factors (smaller first), or null when this a doesn't help.
    static int[] factorFromPeriod(int a, int r, int n) {
        throw new UnsupportedOperationException("TODO: x = a^(r/2) mod n, then gcd(x - 1, n) and gcd(x + 1, n)");
    }

    // CHECKS
    public static void main(String[] args) {
        check("the period of 7 mod 15 is 4", 4, () -> period(7, 15));
        check("the period of 2 mod 21 is 6", 6, () -> period(2, 21));
        check("a good period gives the factors", "[3, 5] [3, 7] [3, 5]", () ->
            Arrays.toString(factorFromPeriod(7, 4, 15)) + " " + Arrays.toString(factorFromPeriod(2, 6, 21)) + " " + Arrays.toString(factorFromPeriod(4, 2, 15)));
        check("an odd period is no use", "3 null", () -> period(4, 21) + " " + Arrays.toString(factorFromPeriod(4, 3, 21)));
        check("a square root of 1 that is -1 is no use", "2 null", () -> period(14, 15) + " " + Arrays.toString(factorFromPeriod(14, 2, 15)));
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
