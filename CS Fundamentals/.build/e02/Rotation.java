// Is b a rotation of a? "erbottlewat" is "waterbottle" cut and swapped.
// Every rotation of a appears inside a + a, so one KMP search answers it in O(n).
public class Rotation {
    static int[] prefixFunction(String p) {
        int[] pi = new int[p.length()];
        int k = 0;
        for (int i = 1; i < p.length(); i++) {
            while (k > 0 && p.charAt(i) != p.charAt(k)) k = pi[k - 1];
            if (p.charAt(i) == p.charAt(k)) k++;
            pi[i] = k;
        }
        return pi;
    }

    static boolean contains(String text, String pat) {
        if (pat.isEmpty()) return true;
        int[] pi = prefixFunction(pat);
        int k = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            while (k > 0 && c != pat.charAt(k)) k = pi[k - 1];
            if (c == pat.charAt(k)) k++;
            if (k == pat.length()) return true;
        }
        return false;
    }

    static boolean isRotation(String a, String b) {
        return a.length() == b.length() && contains(a + a, b);
    }

    public static void main(String[] args) {
        System.out.println(isRotation("waterbottle", "erbottlewat"));   // true
        System.out.println(isRotation("waterbottle", "erbottlewta"));   // false: same letters, wrong order
        System.out.println(isRotation("aa", "aaa"));                    // false: lengths differ
        System.out.println(isRotation("", ""));                         // true
        String a = "ab".repeat(500_000) + "c";                          // 1,000,001 chars
        String b = a.substring(1) + a.charAt(0);
        long t0 = System.nanoTime();
        boolean r = isRotation(a, b);
        System.out.printf("1,000,001 chars: %b in %.1f ms%n", r, (System.nanoTime() - t0) / 1e6);
    }
}
