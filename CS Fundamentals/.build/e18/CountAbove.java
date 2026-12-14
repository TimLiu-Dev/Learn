import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

public class CountAbove {
    static final VectorSpecies<Integer> I = IntVector.SPECIES_PREFERRED;

    static int countScalar(int[] a, int threshold) {
        int n = 0;
        for (int x : a) if (x > threshold) n++;
        return n;
    }

    static int countVector(int[] a, int threshold) {
        int n = 0, i = 0;
        for (int bound = I.loopBound(a.length); i < bound; i += I.length()) {
            var mask = IntVector.fromArray(I, a, i).compare(VectorOperators.GT, threshold);
            n += mask.trueCount();                     // how many lanes said yes
        }
        for (; i < a.length; i++) if (a[i] > threshold) n++;
        return n;
    }

    public static void main(String[] args) {
        int[] a = new int[1_000_003];
        var rnd = new java.util.Random(7);
        for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(1000);
        System.out.println(countScalar(a, 900) + " " + countVector(a, 900));
    }
}
