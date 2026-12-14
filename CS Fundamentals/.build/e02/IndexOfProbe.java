// What does String.indexOf really do? Time it on two adversarial patterns,
// before and after the JIT has compiled it (L16: warm up before you measure).
public class IndexOfProbe {
    static double bestMs(String text, String pat) {
        long best = Long.MAX_VALUE;
        int sink = 0;
        for (int r = 0; r < 7; r++) {
            long t0 = System.nanoTime(); sink += text.indexOf(pat); best = Math.min(best, System.nanoTime() - t0);
        }
        if (sink != -7) throw new AssertionError();          // never found: uses the result
        return best / 1e6;
    }

    static void table(String text) {
        System.out.println("     m   a…ab ms   ba…a ms");
        for (int m : new int[]{10, 100, 200, 300, 1000}) {
            String endsInB = "a".repeat(m - 1) + "b";          // bad for a left-to-right scan
            String startsWithB = "b" + "a".repeat(m - 1);      // bad for a right-to-left scan (BMH)
            System.out.printf("%6d %9.2f %9.2f%n", m, bestMs(text, endsInB), bestMs(text, startsWithB));
        }
    }

    public static void main(String[] args) {
        String text = "a".repeat(1_000_000);
        System.out.println("cold (indexOf not yet compiled by C2):");
        table(text);
        String small = "abcdefghijklmnopqrstuvwxyz".repeat(40);
        int s = 0;
        for (int i = 0; i < 200_000; i++) s += small.indexOf("xyzabcdefghijq" + (char) ('a' + i % 3));   // warm-up calls
        if (s != -200_000) throw new AssertionError();
        System.out.println("warm (after 200,000 warm-up calls):");
        table(text);
    }
}
