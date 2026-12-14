public class Popcount {
    public static void main(String[] args) {
        int bitmap = 0b1011_0010;                 // slots 1, 4, 5 and 7 are in use
        int bit = 1 << 7;
        System.out.println(Integer.bitCount(bitmap & (bit - 1)) + " " + Integer.bitCount(bitmap));
    }
}
