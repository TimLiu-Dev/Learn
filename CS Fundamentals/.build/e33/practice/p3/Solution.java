import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

public class Practice {
    static long[] mulVec(long[][] m, long[] v) {
        long[] out = new long[m.length];
        for (int i = 0; i < m.length; i++)
            for (int j = 0; j < v.length; j++) out[i] += m[i][j] * v[j];
        return out;
    }

    // One trial: O(n^2). If A·B = C it always says true; if not, it says true with probability at most 1/2.
    static boolean freivaldsOnce(long[][] a, long[][] b, long[][] c, Random rnd) {
        long[] r = new long[a.length];
        for (int i = 0; i < r.length; i++) r[i] = rnd.nextInt(2);
        return Arrays.equals(mulVec(a, mulVec(b, r)), mulVec(c, r));
    }

    // Independent trials multiply the error: a wrong C survives all of them with probability at most 2^-trials.
    static boolean probablyEqual(long[][] a, long[][] b, long[][] c, int trials, Random rnd) {
        for (int t = 0; t < trials; t++) if (!freivaldsOnce(a, b, c, rnd)) return false;
        return true;
    }

    // CHECKS
    static long[][] random(int n, Random rnd) {
        long[][] m = new long[n][n];
        for (long[] row : m) for (int j = 0; j < n; j++) row[j] = rnd.nextInt(21) - 10;
        return m;
    }

    static long[][] product(long[][] a, long[][] b) {
        int n = a.length;
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) for (int k = 0; k < n; k++) c[i][j] += a[i][k] * b[k][j];
        return c;
    }

    public static void main(String[] args) {
        check("mulVec multiplies a matrix by a vector", "[5, 11]", () -> Arrays.toString(mulVec(new long[][] {{1, 2}, {3, 4}}, new long[] {1, 2})));
        check("a true product always passes", true, () -> {
            Random rnd = new Random(35);
            for (int t = 0; t < 30; t++) { long[][] a = random(12, rnd), b = random(12, rnd); if (!probablyEqual(a, b, product(a, b), 20, rnd)) return false; }
            return true;
        });
        check("one wrong entry is caught by 30 trials", false, () -> {
            Random rnd = new Random(36);
            for (int t = 0; t < 30; t++) {
                long[][] a = random(12, rnd), b = random(12, rnd), c = product(a, b);
                c[rnd.nextInt(12)][rnd.nextInt(12)] += 1;
                if (probablyEqual(a, b, c, 30, rnd)) return true;
            }
            return false;
        });
        check("an error that cancels in a row sum is still caught", false, () -> {
            Random rnd = new Random(37);
            long[][] a = random(8, rnd), b = random(8, rnd), c = product(a, b);
            c[3][1] += 5; c[3][6] -= 5;
            return probablyEqual(a, b, c, 30, rnd);
        });
        check("a single trial misses one wrong entry about half the time", "between 900 and 1100", () -> {
            Random rnd = new Random(38);
            long[][] a = random(10, rnd), b = random(10, rnd), c = product(a, b);
            c[2][7] += 1;
            int misses = 0;
            for (int t = 0; t < 2000; t++) if (freivaldsOnce(a, b, c, rnd)) misses++;
            return misses >= 900 && misses <= 1100 ? "between 900 and 1100" : misses + " misses";
        });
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
