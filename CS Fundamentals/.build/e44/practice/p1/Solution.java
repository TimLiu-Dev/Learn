import java.util.*;

public class Practice {
    // Each ball draws d bins and joins the least loaded; ties keep the earliest draw.
    static int[] allocate(int balls, int bins, int d, Random rnd) {
        int[] load = new int[bins];
        for (int ball = 0; ball < balls; ball++) {
            int best = rnd.nextInt(bins);
            for (int k = 1; k < d; k++) {
                int other = rnd.nextInt(bins);
                if (load[other] < load[best]) best = other;     // strictly less: a tie keeps the earlier draw
            }
            load[best]++;
        }
        return load;
    }

    // CHECKS
    // returns the scripted numbers in order, whatever the bound
    static final class Script extends Random {
        private final int[] xs; private int i = 0;
        Script(int... xs) { this.xs = xs; }
        @Override public int nextInt(int bound) { return xs[i++]; }
    }

    static String join(int[] a) { StringBuilder sb = new StringBuilder(); for (int x : a) sb.append(sb.length() == 0 ? "" : " ").append(x); return sb.toString(); }

    static int max(int[] a) { return Arrays.stream(a).max().getAsInt(); }

    public static void main(String[] args) {
        check("every ball lands somewhere", 1000, () -> Arrays.stream(allocate(1000, 100, 2, new Random(1))).sum());
        check("one choice follows the draws", "1 0 2", () -> join(allocate(3, 3, 1, new Script(2, 0, 2))));
        check("two choices pick the lighter bin and ties keep the first draw", "1 1 2",
            () -> join(allocate(4, 3, 2, new Script(1, 1, 1, 2, 0, 1, 2, 0))));
        check("two choices flatten the worst bin", true, () -> {
            int one = max(allocate(100_000, 100_000, 1, new Random(5))), two = max(allocate(100_000, 100_000, 2, new Random(5)));
            return two < one && two <= 5;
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
