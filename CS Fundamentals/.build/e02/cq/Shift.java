import java.util.*;

public class Shift {
    public static void main(String[] args) {
        String pat = "abcab";
        int m = pat.length();
        Map<Character, Integer> shift = new HashMap<>();
        for (int i = 0; i < m - 1; i++) shift.put(pat.charAt(i), m - 1 - i);
        StringJoiner out = new StringJoiner(" ");
        for (char c : "abcz".toCharArray()) out.add(String.valueOf(shift.getOrDefault(c, m)));
        System.out.println(out);
    }
}
