import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class Practice {
    // Bits per character: H = -sum of p * log2(p) over the distinct characters.
    static double entropy(String text) {
        if (text.isEmpty()) return 0.0;
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : text.toCharArray()) counts.merge(c, 1, Integer::sum);
        double h = 0.0;
        for (int c : counts.values()) {
            double p = (double) c / text.length();
            h -= p * Math.log(p) / Math.log(2);   // no Math.log2 in Java
        }
        return h;
    }

    // The order-0 bound in whole bytes: ceil(H * n / 8).
    static int orderZeroBytes(String text) {
        return (int) Math.ceil(entropy(text) * text.length() / 8);
    }

    // CHECKS
    public static void main(String[] args) {
        check("one repeated character carries no information", "0.000", () -> String.format("%.3f", entropy("aaaaaaaa")));
        check("two equally likely characters need one bit each", "1.000", () -> String.format("%.3f", entropy("abab")));
        check("four equally likely characters need two bits each", "2.000", () -> String.format("%.3f", entropy("abcdbcda")));
        check("an uneven mix is between the extremes", "0.918", () -> String.format("%.3f", entropy("aab")));
        check("an empty string has entropy zero", "0.000", () -> String.format("%.3f", entropy("")));
        check("the order-0 bound rounds up to whole bytes", "4 1", () -> orderZeroBytes("abcd".repeat(4)) + " " + orderZeroBytes("aab"));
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
