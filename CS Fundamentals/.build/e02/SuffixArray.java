// Suffix arrays: every suffix of s, sorted. Then substring search is binary search,
// and repeats show up as long common prefixes between neighbours.
import java.nio.file.*;
import java.util.*;
import java.util.function.IntPredicate;

public class SuffixArray {
    // Compare suffixes a and b in place, char by char (no substring copies).
    static int compareSuffixes(String s, int a, int b) {
        int i = a, j = b;
        while (i < s.length() && j < s.length()) {
            if (s.charAt(i) != s.charAt(j)) return Character.compare(s.charAt(i), s.charAt(j));
            i++; j++;
        }
        return Integer.compare(s.length() - i, s.length() - j);   // the one that ran out first is smaller
    }

    // Naive: sort the suffixes with that comparator. O(n log n) comparisons, each up to O(n): O(n² log n).
    static int[] naiveSuffixArray(String s) {
        Integer[] idx = new Integer[s.length()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> compareSuffixes(s, a, b));
        return Arrays.stream(idx).mapToInt(Integer::intValue).toArray();
    }

    // Prefix doubling: sort by the first 1, 2, 4, 8 … chars, each round reusing the last round's ranks.
    // About log n rounds of an O(n log n) sort: O(n log² n).
    static int[] suffixArray(String s) {
        int n = s.length();
        if (n == 0) return new int[0];
        int[] rank = new int[n];
        for (int i = 0; i < n; i++) rank[i] = s.charAt(i);   // round 0: rank = the first char
        Integer[] sa = new Integer[n];
        for (int i = 0; i < n; i++) sa[i] = i;
        for (int k = 1; ; k *= 2) {
            final int[] r = rank;
            final int kk = k;
            Comparator<Integer> byPair = (a, b) -> {
                if (r[a] != r[b]) return Integer.compare(r[a], r[b]);
                int ra = a + kk < n ? r[a + kk] : -1, rb = b + kk < n ? r[b + kk] : -1;  // -1 = past the end
                return Integer.compare(ra, rb);
            };
            Arrays.sort(sa, byPair);
            int[] next = new int[n];
            for (int i = 1; i < n; i++) next[sa[i]] = next[sa[i - 1]] + (byPair.compare(sa[i - 1], sa[i]) < 0 ? 1 : 0);
            rank = next;
            if (rank[sa[n - 1]] == n - 1) break;              // all ranks distinct: fully sorted
        }
        return Arrays.stream(sa).mapToInt(Integer::intValue).toArray();
    }

    // Kasai: lcp[i] = longest common prefix of suffixes sa[i-1] and sa[i], in O(n) total.
    static int[] lcpArray(String s, int[] sa) {
        int n = s.length();
        int[] rank = new int[n];
        for (int i = 0; i < n; i++) rank[sa[i]] = i;
        int[] lcp = new int[n];
        int h = 0;
        for (int i = 0; i < n; i++) {                        // suffixes in text order, not sorted order
            if (rank[i] == 0) { h = 0; continue; }
            int j = sa[rank[i] - 1];                         // the suffix sorted just before suffix i
            while (i + h < n && j + h < n && s.charAt(i + h) == s.charAt(j + h)) h++;
            lcp[rank[i]] = h;
            if (h > 0) h--;                                  // dropping one char keeps at least h - 1 in common
        }
        return lcp;
    }

    // Compare the first pat.length() chars of suffix start with pat.
    static int comparePrefix(String s, int start, String pat) {
        for (int k = 0; k < pat.length(); k++) {
            if (start + k == s.length()) return -1;          // suffix ran out: it sorts before pat
            if (s.charAt(start + k) != pat.charAt(k)) return Character.compare(s.charAt(start + k), pat.charAt(k));
        }
        return 0;
    }

    static int firstWhere(int[] sa, IntPredicate pred) {   // first index in sa where pred holds (L18 lower bound)
        int lo = 0, hi = sa.length;
        while (lo < hi) { int mid = (lo + hi) >>> 1; if (pred.test(sa[mid])) hi = mid; else lo = mid + 1; }
        return lo;
    }

    // All suffixes that start with pat sit in one block of sa. Two binary searches find it: O(m log n).
    static int count(String s, int[] sa, String pat) {
        return firstWhere(sa, p -> comparePrefix(s, p, pat) > 0) - firstWhere(sa, p -> comparePrefix(s, p, pat) >= 0);
    }

    static String longestRepeated(String s, int[] sa, int[] lcp) {
        int best = 0;
        for (int i = 1; i < lcp.length; i++) if (lcp[i] > lcp[best]) best = i;
        return lcp.length == 0 ? "" : s.substring(sa[best], sa[best] + lcp[best]);
    }

    static String ms(Runnable block) {
        block.run(); long t0 = System.nanoTime(); block.run();
        return String.format("%.0f ms", (System.nanoTime() - t0) / 1e6);
    }

    public static void main(String[] args) throws Exception {
        String b = "banana";
        int[] sa = suffixArray(b), lcp = lcpArray(b, sa);
        System.out.println(" i  sa[i]  lcp  suffix");
        for (int i = 0; i < sa.length; i++) System.out.printf("%2d %5d %4d  %s%n", i, sa[i], lcp[i], b.substring(sa[i]));
        System.out.println("count(\"ana\") = " + count(b, sa, "ana") + ", longest repeated = \"" + longestRepeated(b, sa, lcp) + "\"");

        String raw = Files.readString(Path.of("data/alice.txt"));
        String book = raw.substring(raw.indexOf("*** START OF") + "*** START OF".length(), raw.indexOf("*** END OF"))
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ");   // letters only, as in Part 2
        int[] bsa = suffixArray(book);
        if (!Arrays.equals(bsa, naiveSuffixArray(book))) throw new AssertionError("builds disagree");
        int n = 0;
        for (int i = book.indexOf("mock turtle"); i >= 0; i = book.indexOf("mock turtle", i + 1)) n++;
        System.out.println("\nbook: " + book.length() + " chars; count(\"mock turtle\") = " + count(book, bsa, "mock turtle")
                + " (indexOf loop: " + n + ")");
        String rep = longestRepeated(book, bsa, lcpArray(book, bsa));
        System.out.println("longest repeated substring (" + rep.length() + " chars): \"" + rep + "\"");

        System.out.println("\nbuild times           naive  doubling");
        System.out.printf("the book          %8s %9s%n", ms(() -> naiveSuffixArray(book)), ms(() -> suffixArray(book)));
        for (int len : new int[]{10_000, 20_000, 40_000}) {   // a periodic text: neighbours share long prefixes
            String ab = "ab".repeat(len / 2);
            System.out.printf("ab… (n = %6d) %8s %9s%n", len, ms(() -> naiveSuffixArray(ab)), ms(() -> suffixArray(ab)));
        }
    }
}
