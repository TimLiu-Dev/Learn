public class Folding {
    public static void main(String[] args) {
        final int a = 6 * 7;        // a constant variable
        int b = 6 * 7;              // an ordinary variable
        String s = "x42";
        System.out.println((("x" + a) == s) + " " + (("x" + b) == s));
    }
}
