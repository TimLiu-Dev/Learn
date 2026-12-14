import java.util.Arrays;

public class Mean {
    public static void main(String[] args) {
        long[] ms = { 10, 10, 10, 10, 10, 10, 10, 10, 10, 1000 };     // already sorted
        long mean = Arrays.stream(ms).sum() / ms.length;
        long p50 = ms[(int) Math.ceil(0.50 * ms.length) - 1];
        long p99 = ms[(int) Math.ceil(0.99 * ms.length) - 1];
        System.out.println("mean=" + mean + " p50=" + p50 + " p99=" + p99);
    }
}
