import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;
import java.util.Arrays;
import java.util.Random;

public class Dot {
    static final VectorSpecies<Float> F = FloatVector.SPECIES_PREFERRED;
    static final VectorSpecies<Integer> I = IntVector.SPECIES_PREFERRED;

    static float dotScalar(float[] a, float[] b) {
        float sum = 0f;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }

    static float dotVector(float[] a, float[] b) {
        var acc = FloatVector.zero(F);
        int i = 0;
        for (int bound = F.loopBound(a.length); i < bound; i += F.length()) {
            var va = FloatVector.fromArray(F, a, i);
            var vb = FloatVector.fromArray(F, b, i);
            acc = va.fma(vb, acc);                       // acc += va * vb, lane by lane
        }
        float sum = acc.reduceLanes(VectorOperators.ADD);
        for (; i < a.length; i++) sum += a[i] * b[i];   // the tail that doesn't fill a vector
        return sum;
    }

    static int sumScalar(int[] a) {
        int sum = 0;
        for (int x : a) sum += x;
        return sum;
    }

    static int sumVector(int[] a) {
        var acc = IntVector.zero(I);
        int i = 0;
        for (int bound = I.loopBound(a.length); i < bound; i += I.length()) {
            acc = acc.add(IntVector.fromArray(I, a, i));
        }
        int sum = acc.reduceLanes(VectorOperators.ADD);
        for (; i < a.length; i++) sum += a[i];
        return sum;
    }

    interface Work { double run(); }

    // median of 15 timed rounds after 15 warm-up rounds; each round = 200 calls
    static double microsPerCall(Work w) {
        double sink = 0;
        double[] t = new double[15];
        for (int round = 0; round < 30; round++) {
            long start = System.nanoTime();
            for (int k = 0; k < 200; k++) sink += w.run();
            if (round >= 15) t[round - 15] = (System.nanoTime() - start) / 200 / 1000.0;
        }
        if (sink == 42) System.out.println();          // keep the results alive
        Arrays.sort(t);
        return t[7];
    }

    public static void main(String[] args) {
        System.out.println("float lanes: " + F.length() + " (" + F.vectorBitSize() + "-bit), int lanes: " + I.length());
        int n = 1_000_003;                               // not a multiple of the lane count
        var rnd = new Random(42);
        float[] a = new float[n], b = new float[n];
        int[] xs = new int[n];
        for (int i = 0; i < n; i++) { a[i] = rnd.nextFloat(); b[i] = rnd.nextFloat(); xs[i] = rnd.nextInt(100); }

        double exact = 0;
        for (int i = 0; i < n; i++) exact += (double) a[i] * b[i];
        System.out.println("dot  scalar = " + dotScalar(a, b) + ", vector = " + dotVector(a, b) + ", double = " + exact);
        System.out.println("sum  scalar = " + sumScalar(xs) + ", vector = " + sumVector(xs));
        System.out.printf("dot  scalar %6.1f µs   vector %6.1f µs%n",
            microsPerCall(() -> dotScalar(a, b)), microsPerCall(() -> dotVector(a, b)));
        System.out.printf("sum  scalar %6.1f µs   vector %6.1f µs%n",
            microsPerCall(() -> sumScalar(xs)), microsPerCall(() -> sumVector(xs)));
    }
}
