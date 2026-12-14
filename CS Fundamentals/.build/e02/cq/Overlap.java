public class Overlap {
    static int count(String text, String pat, int step) {
        int n = 0;
        for (int i = text.indexOf(pat); i >= 0; i = text.indexOf(pat, i + step)) n++;
        return n;
    }

    public static void main(String[] args) {
        String pat = "aa";
        System.out.println(count("aaaa", pat, pat.length()) + " " + count("aaaa", pat, 1));
    }
}
