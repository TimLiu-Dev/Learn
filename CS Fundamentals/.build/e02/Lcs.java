// Longest common substring of a and b: build one suffix array over a + SEP + b.
// The answer is the longest LCP between neighbours that start on different sides of SEP.
import java.nio.file.*;
import java.util.*;

public class Lcs {
    static final char SEP = '\u0001';                    // a char that occurs in neither string

    static int[] lcpArray(String s, int[] sa) {
        int n = s.length();
        int[] rank = new int[n], lcp = new int[n];
        for (int i = 0; i < n; i++) rank[sa[i]] = i;
        int h = 0;
        for (int i = 0; i < n; i++) {
            if (rank[i] == 0) { h = 0; continue; }
            int j = sa[rank[i] - 1];
            while (i + h < n && j + h < n && s.charAt(i + h) == s.charAt(j + h)) h++;
            lcp[rank[i]] = h;
            if (h > 0) h--;
        }
        return lcp;
    }

    static String longestCommon(String a, String b) {
        if (a.indexOf(SEP) >= 0 || b.indexOf(SEP) >= 0) throw new IllegalArgumentException("SEP in input");
        String s = a + SEP + b;
        Integer[] idx = new Integer[s.length()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, (x, y) -> s.substring(x).compareTo(s.substring(y)));   // naive is fine here
        int[] sa = Arrays.stream(idx).mapToInt(Integer::intValue).toArray();
        int[] lcp = lcpArray(s, sa);
        int best = 0, at = 0;
        for (int i = 1; i < s.length(); i++) {
            boolean inA = sa[i] < a.length(), prevInA = sa[i - 1] < a.length();
            if (inA != prevInA && lcp[i] > best) { best = lcp[i]; at = sa[i]; }   // SEP stops any LCP crossing it
        }
        return s.substring(at, at + best);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("\"" + longestCommon("xabcdey", "zzbcdezz") + "\"");
        System.out.println("\"" + longestCommon("abc", "xyz") + "\"");
        String raw = Files.readString(Path.of("data/alice.txt"));
        String book = raw.substring(raw.indexOf("*** START OF") + "*** START OF".length(), raw.indexOf("*** END OF"))
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ");
        // lastIndexOf: the contents page lists the same headings near the top
        String ch1 = book.substring(book.lastIndexOf("chapter i down"), book.lastIndexOf("chapter ii the pool"));
        String ch2 = book.substring(book.lastIndexOf("chapter ii the pool"), book.lastIndexOf("chapter iii a caucus"));
        System.out.println("chapters I and II share: \"" + longestCommon(ch1, ch2) + "\"");
    }
}
