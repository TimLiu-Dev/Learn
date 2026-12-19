import java.util.function.IntPredicate;
import java.util.function.ToDoubleFunction;

// Parallelism inside a core (ILP), across GPU lanes (SIMT), and why matmul suits GPUs.
public class Parallel {
    static double sum1(double[] a) {                     // one chain: each add waits for the last
        double s = 0;
        for (double x : a) s += x;
        return s;
    }

    static double sum4(double[] a) {                     // four independent chains, combined at the end
        double s0 = 0, s1 = 0, s2 = 0, s3 = 0;
        for (int i = 0; i < a.length; i += 4) { s0 += a[i]; s1 += a[i + 1]; s2 += a[i + 2]; s3 += a[i + 3]; }
        return (s0 + s1) + (s2 + s3);
    }

    static double nsPerAdd(ToDoubleFunction<double[]> f, double[] a, int reps) {
        double sink = 0;
        long t0 = System.nanoTime();
        for (int r = 0; r < reps; r++) sink += f.applyAsDouble(a);
        double ns = (double) (System.nanoTime() - t0) / ((long) reps * a.length);
        if (sink == 42.0) System.out.println();          // keep the result alive
        return ns;
    }

    // One warp of 32 lanes runs: 5 common instructions, then if (cond) 20 instructions else 20 others.
    static String warp(IntPredicate cond) {
        boolean anyTrue = false, anyFalse = false;
        for (int lane = 0; lane < 32; lane++) { if (cond.test(lane)) anyTrue = true; else anyFalse = true; }
        int issued = 5 + (anyTrue ? 20 : 0) + (anyFalse ? 20 : 0);
        int useful = 32 * 25;                            // every lane needs 25 instructions
        return String.format("%2d issued, %5.1f%% of lane slots useful", issued, 100.0 * useful / (32 * issued));
    }

    public static void main(String[] args) {
        double[] a = new double[4096];                   // 32 KiB: stays in L1
        for (int i = 0; i < a.length; i++) a[i] = i % 7;
        for (int round = 0; round < 5; round++) {        // early rounds include JIT warm-up
            double one = nsPerAdd(Parallel::sum1, a, 20_000);
            double four = nsPerAdd(Parallel::sum4, a, 20_000);
            System.out.printf("round %d: 1 accumulator %.3f ns/add, 4 accumulators %.3f ns/add%n", round, one, four);
        }
        System.out.println("same sums: " + (sum1(a) == sum4(a)));

        System.out.println("all lanes agree:      " + warp(lane -> true));
        System.out.println("one lane differs:     " + warp(lane -> lane == 7));
        System.out.println("odd and even lanes:   " + warp(lane -> lane % 2 == 0));

        double n = 1024;
        System.out.printf("vector add  flops/byte = %.3f%n", n / (3 * 8 * n));             // c[i] = a[i] + b[i]
        System.out.printf("matmul 1024 flops/byte = %.1f%n", 2 * n * n * n / (3 * 8 * n * n)); // read A, B; write C once
    }
}
