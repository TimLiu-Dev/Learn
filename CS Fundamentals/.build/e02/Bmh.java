// Boyer–Moore–Horspool: compare the window right to left, then jump by the
// bad-character shift of the text char under the pattern's last position.
import java.nio.file.*;
import java.util.*;

public class Bmh {
    static long comparisons = 0;
    static boolean same(char a, char b) { comparisons++; return a == b; }

    // shift[c] = how far the window may jump when c sits under the pattern's last position.
    static int[] shiftTable(String pat) {
        int m = pat.length();
        int[] shift = new int[Character.MAX_VALUE + 1];
        Arrays.fill(shift, m);                               // c not in the pattern: jump the whole length
        for (int i = 0; i < m - 1; i++) shift[pat.charAt(i)] = m - 1 - i;  // the last occurrence wins
        return shift;                                        // (the final char is left out, or a shift could be 0)
    }

    static List<Integer> bmhSearch(String text, String pat) {
        if (pat.isEmpty()) throw new IllegalArgumentException("empty pattern");
        int m = pat.length();
        int[] shift = shiftTable(pat);
        List<Integer> out = new ArrayList<>();
        int s = 0;                                           // where the window starts
        while (s <= text.length() - m) {
            int j = m - 1;
            while (j >= 0 && same(text.charAt(s + j), pat.charAt(j))) j--;   // right to left
            if (j < 0) out.add(s);
            s += shift[text.charAt(s + m - 1)];
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        int[] t = shiftTable("abcab");
        System.out.println("shifts for abcab: a=" + t['a'] + " b=" + t['b'] + " c=" + t['c'] + " z=" + t['z']);

        String book = Files.readString(Path.of("data/alice.txt"));
        int n = book.length();
        System.out.println("\nnatural text: the book, n = " + n);
        System.out.println("pattern                 m  matches  comparisons  per text char  agrees with indexOf");
        for (String p : List.of("the", "Alice", "Wonderland", "Queen of Hearts", "said the Mock Turtle")) {
            comparisons = 0;
            List<Integer> found = bmhSearch(book, p);
            List<Integer> expected = new ArrayList<>();
            for (int i = book.indexOf(p); i >= 0; i = book.indexOf(p, i + 1)) expected.add(i);
            System.out.printf("%-22s %2d %8d %12d %14.3f  %b%n", "\"" + p + "\"", p.length(), found.size(),
                    comparisons, (double) comparisons / n, found.equals(expected));
        }

        String text = "a".repeat(1_000_000);
        System.out.println("\nadversarial text: a × 1000000, pattern = b + a × (m-1)");
        System.out.println("     m   comparisons  per text char      ms");
        for (int m : new int[]{10, 100, 1000}) {
            String pat = "b" + "a".repeat(m - 1);
            comparisons = 0;
            long t0 = System.nanoTime();
            bmhSearch(text, pat);
            System.out.printf("%6d %13d %14.1f %7.1f%n", m, comparisons, comparisons / 1e6, (System.nanoTime() - t0) / 1e6);
        }
    }
}
