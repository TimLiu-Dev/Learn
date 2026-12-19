import java.util.Objects;

// T(n) = a·T(n/b) + n^d, with T(1) = 1, for n a power of b.
public class Practice {
    static long pow(long x, int e) { long r = 1; for (int i = 0; i < e; i++) r *= x; return r; }

    static long direct(int a, int b, int d, long n) {
        throw new UnsupportedOperationException("TODO: T(1) = 1; otherwise a * T(n / b) + n^d");
    }

    static long levelSum(int a, int b, int d, long n) {
        throw new UnsupportedOperationException("TODO: add a^j * (n / b^j)^d for every level j, down to the leaves");
    }

    // "root" when the level costs shrink, "equal" when they're all the same, "leaves" when they grow.
    static String masterCase(int a, int b, int d) {
        throw new UnsupportedOperationException("TODO: compare a with b^d");
    }

    // CHECKS
    public static void main(String[] args) {
        check("direct follows the recurrence", "32 11 117", () -> direct(2, 2, 1, 8) + " " + direct(1, 2, 0, 1024) + " " + direct(3, 3, 2, 9));
        check("the level sum equals the recurrence", "all equal", () -> {
            int[][] cases = {{2, 2, 1}, {3, 2, 1}, {7, 2, 2}, {1, 2, 1}, {4, 2, 2}, {9, 3, 2}, {1, 3, 0}};
            for (int[] c : cases) {
                long n = 1;
                for (int i = 0; i < 9; i++, n *= c[1])
                    if (direct(c[0], c[1], c[2], n) != levelSum(c[0], c[1], c[2], n)) return "differs at a=" + c[0] + " b=" + c[1] + " d=" + c[2] + " n=" + n;
            }
            return "all equal";
        });
        check("the three cases", "root equal leaves equal", () -> masterCase(2, 2, 2) + " " + masterCase(2, 2, 1) + " " + masterCase(7, 2, 2) + " " + masterCase(1, 2, 0));
        check("exact ties are spotted even where logarithms round", "equal equal equal", () -> masterCase(9, 3, 2) + " " + masterCase(1000, 10, 3) + " " + masterCase(27, 3, 3));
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
