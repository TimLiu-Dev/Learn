import java.util.Locale;

public class Taylor {
    // 1 + x + x²/2! + … + xⁿ/n!, each term built from the last one.
    static double expTaylor(double x, int degree) {
        double term = 1, sum = 1;
        for (int k = 1; k <= degree; k++) { term *= x / k; sum += term; }
        return sum;
    }

    // x − x³/3! + x⁵/5! − …, terms up to x^(2·terms−1).
    static double sinTaylor(double x, int terms) {
        double term = x, sum = x;
        for (int k = 1; k < terms; k++) { term *= -x * x / ((2 * k) * (2 * k + 1)); sum += term; }
        return sum;
    }

    // Shift x by a whole number of turns (2π) so it lands in [−π, π], where the series is short and safe.
    static double sinReduced(double x, int terms) { return sinTaylor(x - 2 * Math.PI * Math.rint(x / (2 * Math.PI)), terms); }

    static String e(double x) { return String.format(Locale.ROOT, "%.1e", x); }
    static String g(double x) { return String.format(Locale.ROOT, "%.6e", x); }

    public static void main(String[] args) {
        System.out.println("1. eˣ at x = 1 from its Taylor polynomial: actual error vs the remainder bound e/(n+1)!");
        double fact = 1;
        for (int n = 1; n <= 16; n++) {
            fact *= (n + 1);                                      // (n+1)!
            if (n % 3 == 1) System.out.println("   degree " + String.format(Locale.ROOT, "%2d", n) + "   error " + e(Math.abs(expTaylor(1.0, n) - Math.E)) + "   bound " + e(Math.E / fact));
        }
        System.out.println("2. sin x from 100 terms of its series, straight vs range-reduced");
        for (double x : new double[] {1.0, 10.0, 40.0})
            System.out.println("   x = " + String.format(Locale.ROOT, "%4.1f", x) + "   Math.sin " + g(Math.sin(x)) + "   straight " + g(sinTaylor(x, 100)) + "   reduced " + g(sinReduced(x, 100)));
        System.out.println("3. e^-20 = " + g(Math.exp(-20.0)) + "   straight series " + g(expTaylor(-20.0, 100)) + "   1 / series(20) " + g(1 / expTaylor(20.0, 100)));
    }
}
