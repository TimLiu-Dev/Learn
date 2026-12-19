import java.util.Objects;

// T(n) = a·T(n/b) + n^d, with T(1) = 1, for n a power of b.
public class Practice {
    static long pow(long x, int e) { long r = 1; for (int i = 0; i < e; i++) r *= x; return r; }

    static long direct(int a, int b, int d, long n) {
        return n == 1 ? 1 : a * direct(a, b, d, n / b) + pow(n, d);
    }

    static long levelSum(int a, int b, int d, long n) {
        long total = 0, nodes = 1, size = n;     // nodes = a^j, size = n / b^j
        while (true) {
            total += nodes * pow(size, d);
            if (size == 1) return total;          // the leaves: (n/b^L)^d = 1 each
            nodes *= a;
            size /= b;
        }
    }

    // The level ratio is r = a / b^d. Compare whole numbers, never logarithms in floating point.
    static String masterCase(int a, int b, int d) {
        long bd = pow(b, d);
        if (a < bd) return "root";
        if (a == bd) return "equal";
        return "leaves";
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
