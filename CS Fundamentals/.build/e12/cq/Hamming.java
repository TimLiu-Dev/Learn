public class Hamming {
    public static void main(String[] args) {
        int a = 0b1011, b = 0b0110;                      // two 4-bit LSH signatures
        int differ = Integer.bitCount(a ^ b);
        System.out.println(differ + " " + (double) differ / 4 * 180);
    }
}
