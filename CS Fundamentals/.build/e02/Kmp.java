// Naive search vs Knuth–Morris–Pratt. Both count character comparisons, so the
// difference shows up as a number, not just a time.
import java.nio.file.*;
import java.util.*;
import java.util.function.IntSupplier;

public class Kmp {
    static long comparisons = 0;
    static boolean same(char a, char b) { comparisons++; return a == b; }

    // Try every start; compare left to right until a mismatch. O(n·m) in the worst case.
    static List<Integer> naiveSearch(String text, String pat) {
        List<Integer> out = new ArrayList<>();
        for (int s = 0; s <= text.length() - pat.length(); s++) {
            int j = 0;
            while (j < pat.length() && same(text.charAt(s + j), pat.charAt(j))) j++;
            if (j == pat.length()) out.add(s);
        }
        return out;
    }

    // pi[i] = length of the longest proper prefix of pat[0..i] that is also a suffix of it.
    static int[] prefixFunction(String pat) {
        int[] pi = new int[pat.length()];
        int k = 0;                                           // length of the current border
        for (int i = 1; i < pat.length(); i++) {
            while (k > 0 && pat.charAt(i) != pat.charAt(k)) k = pi[k - 1];  // next shorter border
            if (pat.charAt(i) == pat.charAt(k)) k++;
            pi[i] = k;
        }
        return pi;
    }

    // KMP: i only moves forward through the text. On a mismatch, the pattern slides by
    // reusing what we already matched (k = pi[k - 1]) instead of re-reading the text. O(n + m).
    static List<Integer> kmpSearch(String text, String pat) {
        if (pat.isEmpty()) throw new IllegalArgumentException("empty pattern");
        int[] pi = prefixFunction(pat);
        List<Integer> out = new ArrayList<>();
        int k = 0;                                           // how many pattern chars match so far
        for (int i = 0; i < text.length(); i++) {
            while (k > 0 && !same(text.charAt(i), pat.charAt(k))) k = pi[k - 1];
            if (k == 0 && !same(text.charAt(i), pat.charAt(0))) continue;
            k++;
            if (k == pat.length()) { out.add(i - k + 1); k = pi[k - 1]; }
        }
        return out;
    }

    static int sink;
    // Best of 5 runs, in ms; the result goes to a field so the JIT can't drop the work.
    static double best(IntSupplier block) {
        long bestNs = Long.MAX_VALUE;
        for (int r = 0; r < 5; r++) {
            long t0 = System.nanoTime(); sink += block.getAsInt(); bestNs = Math.min(bestNs, System.nanoTime() - t0);
        }
        return bestNs / 1e6;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("pi(ababaca) = " + Arrays.toString(prefixFunction("ababaca")));
        System.out.println("pi(aabaaab) = " + Arrays.toString(prefixFunction("aabaaab")));
        System.out.println("kmp(abababca, abab) = " + kmpSearch("abababca", "abab"));   // overlapping matches count

        String book = Files.readString(Path.of("data/alice.txt"));
        comparisons = 0; List<Integer> a = naiveSearch(book, "Alice"); long naiveC = comparisons;
        comparisons = 0; List<Integer> b = kmpSearch(book, "Alice"); long kmpC = comparisons;
        System.out.println("\"Alice\" in the book (n = " + book.length() + "): naive " + a.size() + " matches, "
                + naiveC + " comparisons; KMP " + b.size() + " matches, " + kmpC + " comparisons");

        int n = 1_000_000;
        String text = "a".repeat(n);                         // the adversarial text: all a's
        System.out.println("\ntext = a × " + n + ", pattern = a × (m-1) + b (never found)");
        System.out.println("     m   naive comparisons    KMP comparisons   naive ms    KMP ms");
        for (int m : new int[]{10, 100, 1000}) {
            String pat = "a".repeat(m - 1) + "b";
            comparisons = 0; naiveSearch(text, pat); long nc = comparisons;
            comparisons = 0; kmpSearch(text, pat); long kc = comparisons;
            double tn = best(() -> naiveSearch(text, pat).size());
            double tk = best(() -> kmpSearch(text, pat).size());
            System.out.printf("%6d %19d %18d %10.1f %9.1f%n", m, nc, kc, tn, tk);
        }
    }
}
