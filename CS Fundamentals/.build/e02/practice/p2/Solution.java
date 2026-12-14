import java.util.*;

public class Practice {
    // First index of pat in text, or -1. Boyer–Moore–Horspool with a bad-character table.
    static int horspool(String text, String pat) {
        int m = pat.length();
        if (m == 0) return 0;
        Map<Character, Integer> shift = new HashMap<>();     // missing key = char not in pattern: shift m
        for (int i = 0; i < m - 1; i++) shift.put(pat.charAt(i), m - 1 - i);   // the last occurrence wins
        int s = 0;
        while (s <= text.length() - m) {
            int j = m - 1;
            while (j >= 0 && text.charAt(s + j) == pat.charAt(j)) j--;   // right to left
            if (j < 0) return s;
            s += shift.getOrDefault(text.charAt(s + m - 1), m);
        }
        return -1;
    }

    // CHECKS
    public static void main(String[] args) {
        check("finds a word in a sentence", 4, () -> horspool("the cheshire cat", "cheshire"));
        check("finds a word at the end", 13, () -> horspool("the cheshire cat", "cat"));
        check("not found, too long and empty", "-1 -1 0", () -> horspool("rabbit", "hole") + " " + horspool("ab", "abc") + " " + horspool("abc", ""));
        check("a repeated char uses its last position in the pattern", 1, () -> horspool("xabcab", "abcab"));
        check("chars outside Latin-1 work", 4, () -> horspool("so “mad” here", "mad"));
        check("agrees with indexOf on 3000 random cases", true, () -> {
            Random rnd = new Random(7);
            for (int t = 0; t < 3000; t++) {
                StringBuilder text = new StringBuilder(), pat = new StringBuilder();
                for (int i = rnd.nextInt(30); i > 0; i--) text.append("abc".charAt(rnd.nextInt(3)));
                for (int i = 1 + rnd.nextInt(4); i > 0; i--) pat.append("abc".charAt(rnd.nextInt(3)));
                if (text.indexOf(pat.toString()) != horspool(text.toString(), pat.toString())) return "text=" + text + " pat=" + pat;
            }
            return true;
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
