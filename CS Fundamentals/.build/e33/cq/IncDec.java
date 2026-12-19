public class IncDec {
    static int flips = 0;

    // Count the bits that change between two values.
    static int step(int from, int to) {
        flips += Integer.bitCount(from ^ to);
        return to;
    }

    public static void main(String[] args) {
        int x = 7;                                       // 0111
        for (int i = 0; i < 4; i++) {
            x = step(x, x + 1);                          // increment
            x = step(x, x - 1);                          // decrement
        }
        System.out.println(flips);
    }
}
