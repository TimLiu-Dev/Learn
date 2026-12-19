import java.util.Locale;

public class Newton {
    static String e(double x) { return String.format(Locale.ROOT, "%.1e", x); }
    static String d(double x) { return String.format(Locale.ROOT, "%.15f", x); }

    public static void main(String[] args) {
        System.out.println("1. Newton for x² − 2 = 0 from x = 1: x ← x − (x² − 2) / 2x");
        double x = 1.0;
        for (int k = 1; k <= 6; k++) {
            x -= (x * x - 2) / (2 * x);
            System.out.println("   step " + k + "   x = " + d(x) + "   error " + e(Math.abs(x - Math.sqrt(2.0))));
        }

        System.out.println("2. Newton for x³ − 2x + 2 = 0 from x = 0");
        x = 0.0;
        StringBuilder seen = new StringBuilder("   x = 0.0");
        for (int k = 0; k < 6; k++) { x -= (x * x * x - 2 * x + 2) / (3 * x * x - 2); seen.append(", ").append(x); }
        System.out.println(seen + "   (a cycle, never a root)");

        System.out.println("3. Minimise g(x) = x² + eˣ: where is g'(x) = 2x + eˣ zero?");
        double gd = 0.0;
        int steps = 0;
        while (Math.abs(2 * gd + Math.exp(gd)) > 1e-12) { gd -= 0.1 * (2 * gd + Math.exp(gd)); steps++; }   // gradient descent, rate 0.1
        System.out.println("   gradient descent: x = " + d(gd) + " after " + steps + " steps");
        double nt = 0.0;
        steps = 0;
        while (Math.abs(2 * nt + Math.exp(nt)) > 1e-12) { nt -= (2 * nt + Math.exp(nt)) / (2 + Math.exp(nt)); steps++; }  // Newton on g'
        System.out.println("   Newton on g':     x = " + d(nt) + " after " + steps + " steps");
    }
}
