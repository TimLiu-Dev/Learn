public class SeqWrap {
    public static void main(String[] args) {
        int a = 0xFFFFFFF0;          // sequence number 4,294,967,280: just before the 32-bit wrap
        int b = a + 0x20;            // 32 bytes later, it wraps around to 16
        System.out.println(Integer.compareUnsigned(b, a) > 0);   // "is b after a?" as plain unsigned numbers
        System.out.println(b - a > 0);                           // "is b after a?" modulo 2^32
    }
}
