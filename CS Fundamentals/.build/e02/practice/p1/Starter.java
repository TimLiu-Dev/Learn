import java.util.*;

public class Practice {
    // pi[i] = length of the longest proper prefix of s[0..i] that is also a suffix of it.
    static int[] prefixFunction(String s) {
        int[] pi = new int[s.length()];
        throw new UnsupportedOperationException("TODO: one left-to-right pass, falling back with k = pi[k - 1]");
    }

    // The shortest t such that s equals t repeated a whole number of times.
    static String repeatUnit(String s) {
        throw new UnsupportedOperationException("TODO: use the candidate period n - pi[n - 1]");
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
