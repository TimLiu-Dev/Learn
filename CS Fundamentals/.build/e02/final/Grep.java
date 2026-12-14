// grepf: a tiny `grep -F` (fixed-string search) with three interchangeable matchers.
// usage: java Grep.java [-a kmp|bmh|jdk] [-n] [-c] PATTERN FILE...      or: java Grep.java --selftest
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Grep {
    interface Matcher { int indexIn(String text, int from); }   // first match at or after from, or -1

    static final class Kmp implements Matcher {
        private final String pat;
        private final int[] pi;                              // built once per pattern, reused per line
        Kmp(String pat) {
            this.pat = pat;
            pi = new int[pat.length()];
            for (int i = 1, k = 0; i < pat.length(); i++) {
                while (k > 0 && pat.charAt(i) != pat.charAt(k)) k = pi[k - 1];
                if (pat.charAt(i) == pat.charAt(k)) k++;
                pi[i] = k;
            }
        }
        public int indexIn(String text, int from) {
            if (pat.isEmpty()) return Math.min(Math.max(from, 0), text.length());
            int k = 0;
            for (int i = Math.max(from, 0); i < text.length(); i++) {
                while (k > 0 && text.charAt(i) != pat.charAt(k)) k = pi[k - 1];
                if (text.charAt(i) == pat.charAt(k)) k++;
                if (k == pat.length()) return i - k + 1;
            }
            return -1;
        }
    }

    static final class Bmh implements Matcher {
        private final String pat;
        private final int[] shift = new int[Character.MAX_VALUE + 1];
        Bmh(String pat) {
            this.pat = pat;
            Arrays.fill(shift, pat.length());
            for (int i = 0; i < pat.length() - 1; i++) shift[pat.charAt(i)] = pat.length() - 1 - i;
        }
        public int indexIn(String text, int from) {
            int m = pat.length();
            if (m == 0) return Math.min(Math.max(from, 0), text.length());
            int s = Math.max(from, 0);
            while (s <= text.length() - m) {
                int j = m - 1;
                while (j >= 0 && text.charAt(s + j) == pat.charAt(j)) j--;
                if (j < 0) return s;
                s += shift[text.charAt(s + m - 1)];
            }
            return -1;
        }
    }

    record Jdk(String pat) implements Matcher {
        public int indexIn(String text, int from) { return text.indexOf(pat, from); }
    }

    static Matcher matcher(String alg, String pat) {
        return switch (alg) {
            case "kmp" -> new Kmp(pat);
            case "bmh" -> new Bmh(pat);
            case "jdk" -> new Jdk(pat);
            default -> throw new IllegalArgumentException("unknown algorithm: " + alg);
        };
    }

    static int countAll(Matcher m, String text) {            // every occurrence, overlaps included
        int n = 0;
        for (int i = m.indexIn(text, 0); i >= 0; i = m.indexIn(text, i + 1)) n++;
        return n;
    }

    static String randomString(Random rnd, String alphabet, int maxLen) {
        char[] cs = new char[rnd.nextInt(maxLen)];
        for (int i = 0; i < cs.length; i++) cs[i] = alphabet.charAt(rnd.nextInt(alphabet.length()));
        return new String(cs);
    }

    static void selfTest() throws IOException {
        Random rnd = new Random(2026);
        int cases = 0;
        for (int t = 0; t < 200_000; t++) {
            String alphabet = t % 2 == 0 ? "ab" : "abc";
            String text = randomString(rnd, alphabet, 40), pat = randomString(rnd, alphabet, 6);
            int from = rnd.nextInt(-2, 45);
            int expected = text.indexOf(pat, from);
            for (String alg : List.of("kmp", "bmh")) {
                int got = matcher(alg, pat).indexIn(text, from);
                if (got != expected) throw new AssertionError(alg + ": text=\"" + text + "\" pat=\"" + pat
                        + "\" from=" + from + ": got " + got + ", indexOf says " + expected);
            }
            cases++;
        }
        System.out.println("differential test: " + cases + " random cases, kmp and bmh agree with indexOf");

        // Warm-up (L16): run every matcher 200,000 times on small inputs that take every branch (found, not
        // found, odd from values, Latin-1 and UTF-16 strings), so C2 compiles it, indexOf intrinsic included,
        // before anything is timed. The book's curly quotes make it a UTF-16 string (JEP 254, compact strings).
        String latin = "abcdefghijklmnopqrstuvwxyz".repeat(40), wide = latin + "“”";
        for (String alg : List.of("kmp", "bmh", "jdk")) {
            Matcher found = matcher(alg, "klmnopqrstu"), missing = matcher(alg, "xyzabcdefghijq");
            long sink = 0;
            for (int i = 0; i < 200_000; i++) {
                String small = i % 2 == 0 ? latin : wide;
                sink += found.indexIn(small, i % 1100 - 5) + missing.indexIn(small, i % 9);
            }
            if (sink == 42) System.out.println();
        }

        String book = Files.readString(Path.of("data/alice.txt")).repeat(10);   // natural text, 1.7 M chars
        String aaa = "a".repeat(1_000_000);                                        // adversarial text
        String[][] runs = {{"book × 10", book, "Mock Turtle"},
                {"a × 1M", aaa, "a".repeat(99) + "b"}, {"a × 1M", aaa, "b" + "a".repeat(99)}};
        System.out.println("\ntext       pattern            count     kmp ms    bmh ms    jdk ms");
        for (String[] run : runs) {
            String text = run[1], pat = run[2];
            double[] times = new double[3];
            String[] algs = {"kmp", "bmh", "jdk"};
            for (int a = 0; a < 3; a++) {
                Matcher m = matcher(algs[a], pat);
                for (int r = 0; r < 3; r++) countAll(m, text);
                long best = Long.MAX_VALUE;
                for (int r = 0; r < 5; r++) {
                    long t0 = System.nanoTime(); countAll(m, text); best = Math.min(best, System.nanoTime() - t0);
                }
                times[a] = best / 1e6;
            }
            String label = pat.length() > 12
                    ? pat.substring(0, 3) + "…" + pat.substring(pat.length() - 2) + " (m=" + pat.length() + ")" : pat;
            System.out.printf("%-10s %-18s %5d %10.2f %9.2f %9.2f%n", run[0], label, countAll(new Jdk(pat), text),
                    times[0], times[1], times[2]);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--selftest")) { selfTest(); return; }
        String alg = "bmh";
        boolean numbers = false, countOnly = false;
        int i = 0;
        for (; i < args.length && args[i].startsWith("-"); i++) {
            switch (args[i]) {
                case "-a" -> alg = args[++i];
                case "-n" -> numbers = true;
                case "-c" -> countOnly = true;
                default -> { System.err.println("unknown option " + args[i]); return; }
            }
        }
        if (args.length - i < 2) { System.err.println("usage: grepf [-a kmp|bmh|jdk] [-n] [-c] PATTERN FILE..."); return; }
        Matcher m = matcher(alg, args[i]);
        List<String> files = Arrays.asList(args).subList(i + 1, args.length);
        for (String f : files) {
            String prefix = files.size() > 1 ? f + ":" : "";
            int count = 0, no = 0;
            try (BufferedReader in = Files.newBufferedReader(Path.of(f))) {
                for (String line; (line = in.readLine()) != null; ) {
                    no++;
                    if (m.indexIn(line, 0) >= 0) {
                        count++;
                        if (!countOnly) System.out.println(prefix + (numbers ? no + ":" : "") + line);
                    }
                }
            }
            if (countOnly) System.out.println(prefix + count);
        }
    }
}
