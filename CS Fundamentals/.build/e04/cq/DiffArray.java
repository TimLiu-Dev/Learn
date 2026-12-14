import java.util.*;

public class DiffArray {
    public static void main(String[] args) {
        long[] d = new long[7];
        d[1] += 2; d[4] -= 2;                                // add 2 to [1, 4)
        d[3] += 1; d[6] -= 1;                                // add 1 to [3, 6)
        long[] a = new long[6];
        long run = 0;
        for (int i = 0; i < 6; i++) { run += d[i]; a[i] = run; }
        System.out.println(Arrays.toString(a));
    }
}
