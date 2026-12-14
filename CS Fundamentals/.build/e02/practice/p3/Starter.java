import java.util.*;
import java.util.function.IntPredicate;

public class Practice {
    // Given: every suffix start of s, sorted by the suffix (naive build; fine for practice sizes).
    static int[] suffixArray(String s) {
        Integer[] idx = new Integer[s.length()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, Comparator.comparing(s::substring));
        return Arrays.stream(idx).mapToInt(Integer::intValue).toArray();
    }

    // Given: the first pat.length() chars of suffix start, compared with pat (a suffix that runs out sorts first).
    static int comparePrefix(String s, int start, String pat) {
        for (int k = 0; k < pat.length(); k++) {
            if (start + k == s.length()) return -1;
            if (s.charAt(start + k) != pat.charAt(k)) return Character.compare(s.charAt(start + k), pat.charAt(k));
        }
        return 0;
    }

    static int count(String s, int[] sa, String pat) {
        throw new UnsupportedOperationException("TODO: two lower-bound binary searches over sa");
    }

    static String longestRepeated(String s, int[] sa) {
        throw new UnsupportedOperationException("TODO: the longest common prefix of any two neighbours in sa");
    }

    // CHECKS
    public static void main(String[] args) {
        check("counts every occurrence, overlaps included", "2 3 3", () -> countOf("banana", "ana") + " " + countOf("banana", "a") + " " + countOf("aaaa", "aa"));
        check("absent and too-long patterns count 0", "0 0 0", () -> countOf("banana", "nab") + " " + countOf("banana", "bananas") + " " + countOf("", "a"));
        check("agrees with an indexOf loop on random strings", true, () -> {
            Random rnd = new Random(3);
            for (int t = 0; t < 500; t++) {
                StringBuilder s = new StringBuilder(), pat = new StringBuilder();
                for (int i = rnd.nextInt(25); i > 0; i--) s.append("ab".charAt(rnd.nextInt(2)));
                for (int i = 1 + rnd.nextInt(3); i > 0; i--) pat.append("ab".charAt(rnd.nextInt(2)));
                int expected = 0;
                for (int i = 0; i < s.length(); i++) if (s.toString().startsWith(pat.toString(), i)) expected++;
                if (expected != countOf(s.toString(), pat.toString())) return "s=" + s + " pat=" + pat;
            }
            return true;
        });
        check("longest repeated substring", "ana aaa abcd", () -> longestRepeated("banana", suffixArray("banana")) + " "
                + longestRepeated("aaaa", suffixArray("aaaa")) + " " + longestRepeated("abcdxabcdy", suffixArray("abcdxabcdy")));
        check("nothing repeats", "", () -> longestRepeated("abc", suffixArray("abc")) + longestRepeated("", suffixArray("")));
    }

    static int countOf(String s, String pat) { return count(s, suffixArray(s), pat); }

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
