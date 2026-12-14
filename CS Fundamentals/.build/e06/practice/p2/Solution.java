import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Practice {
    // RFC 1951 3.2.2: count codes per length, find the first code of each length, then hand out codes in symbol order.
    static List<String> canonicalCodes(int[] lengths) {
        int maxLen = Arrays.stream(lengths).max().orElse(0);
        int[] blCount = new int[maxLen + 1];
        for (int len : lengths) if (len > 0) blCount[len]++;         // step 1
        int[] nextCode = new int[maxLen + 1];
        int code = 0;
        for (int bits = 1; bits <= maxLen; bits++) {                  // step 2
            code = (code + blCount[bits - 1]) << 1;
            nextCode[bits] = code;
        }
        List<String> codes = new ArrayList<>();
        for (int len : lengths) {                                     // step 3, in symbol order
            if (len == 0) { codes.add(""); continue; }
            String bits = Integer.toBinaryString(nextCode[len]++);
            codes.add("0".repeat(len - bits.length()) + bits);
        }
        return codes;
    }

    // CHECKS
    public static void main(String[] args) {
        check("the RFC's first example ABCD", List.of("10", "0", "110", "111"), () -> canonicalCodes(new int[] {2, 1, 3, 3}));
        check("the RFC's worked example A to H", List.of("010", "011", "100", "101", "110", "00", "1110", "1111"),
            () -> canonicalCodes(new int[] {3, 3, 3, 3, 3, 2, 4, 4}));
        check("equal lengths count up in symbol order", List.of("00", "01", "10", "11"), () -> canonicalCodes(new int[] {2, 2, 2, 2}));
        check("unused symbols get no code and use none up", List.of("", "0", "", "10", "11"), () -> canonicalCodes(new int[] {0, 1, 0, 2, 2}));
        check("no code is a prefix of another", true, () -> {
            List<String> codes = canonicalCodes(new int[] {4, 1, 3, 2, 4});
            for (int i = 0; i < codes.size(); i++)
                for (int j = 0; j < codes.size(); j++)
                    if (i != j && codes.get(j).startsWith(codes.get(i))) return false;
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
