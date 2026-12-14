public class ZigZag {
    public static void main(String[] args) {
        int n = -3;
        System.out.println((n << 1) ^ (n >> 31));
    }
}
