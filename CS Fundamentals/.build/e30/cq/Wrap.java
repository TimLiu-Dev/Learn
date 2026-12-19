public class Wrap {
    static boolean biggerAfterIncrement(int x) {
        return x + 1 > x;     // clang -O2 compiles the C version to "return 1"
    }

    public static void main(String[] args) {
        System.out.println(biggerAfterIncrement(41) + " " + biggerAfterIncrement(Integer.MAX_VALUE));
    }
}
