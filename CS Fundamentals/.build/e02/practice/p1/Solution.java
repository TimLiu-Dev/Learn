import java.util.*;

public class Practice {
    // pi[i] = length of the longest proper prefix of s[0..i] that is also a suffix of it.
    static int[] prefixFunction(String s) {
        int[] pi = new int[s.length()];
        int k = 0;                                           // length of the current border
        for (int i = 1; i < s.length(); i++) {
            while (k > 0 && s.charAt(i) != s.charAt(k)) k = pi[k - 1];   // try the next shorter border
            if (s.charAt(i) == s.charAt(k)) k++;
            pi[i] = k;
        }
        return pi;
    }

    // The shortest t such that s equals t repeated a whole number of times.
    static String repeatUnit(String s) {
        if (s.isEmpty()) return s;
        int n = s.length();
        int p = n - prefixFunction(s)[n - 1];                // s[i] == s[i + p] for every valid i
        return n % p == 0 ? s.substring(0, p) : s;           // only a whole number of copies counts
    }

    // CHECKS
    public static void main(String[] args) {
        check("the prefix function of ababaca", "[0, 0, 1, 2, 3, 0, 1]", () -> Arrays.toString(prefixFunction("ababaca")));
        check("the prefix function falls back to shorter borders", "[0, 1, 0, 1, 2, 2, 3]", () -> Arrays.toString(prefixFunction("aabaaab")));
        check("a string made of copies gives the copy", "abc", () -> repeatUnit("abcabcabc"));
        check("aaaa gives a", "a", () -> repeatUnit("aaaa"));
        check("a period that doesn't divide the length is no unit", "abcab", () -> repeatUnit("abcab"));
        check("short and empty strings", "|x|xy", () -> repeatUnit("") + "|" + repeatUnit("x") + "|" + repeatUnit("xy"));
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
