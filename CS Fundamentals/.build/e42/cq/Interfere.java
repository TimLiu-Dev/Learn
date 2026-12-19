import java.util.Locale;

public class Interfere {
    public static void main(String[] args) {
        double h = 1 / Math.sqrt(2);
        double a0 = 1, a1 = 0;                          // amplitudes of |0> and |1>: start in |0>
        for (int step = 0; step < 2; step++) {          // apply H twice
            double n0 = h * a0 + h * a1, n1 = h * a0 - h * a1;
            a0 = n0; a1 = n1;
        }
        System.out.println(String.format(Locale.ROOT, "%.2f %.2f", a0 * a0, a1 * a1));
    }
}
