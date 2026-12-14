public class SignBits {
    public static void main(String[] args) {
        byte[] h = {0, 0, (byte) 0xC8};                              // a 24-bit frame length: 200
        int wrong = h[0] << 16 | h[1] << 8 | h[2];
        int right = (h[0] & 0xff) << 16 | (h[1] & 0xff) << 8 | (h[2] & 0xff);
        System.out.println(wrong + " " + right);
    }
}
