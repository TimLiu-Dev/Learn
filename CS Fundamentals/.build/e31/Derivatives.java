import java.util.Locale;
import java.util.function.DoubleUnaryOperator;

public class Derivatives {
    // Slope of the secant line from x to x + h: rise over run.
    static double forward(DoubleUnaryOperator f, double x, double h) { return (f.applyAsDouble(x + h) - f.applyAsDouble(x)) / h; }
    // Symmetric version: from x - h to x + h.
    static double central(DoubleUnaryOperator f, double x, double h) { return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h); }

    static String f4(double x) { return String.format(Locale.ROOT, "%9.6f", x); }
    static String e3(double x) { return String.format(Locale.ROOT, "%.1e", x); }

    public static void main(String[] args) {
        System.out.println("1. The slope of x² at x = 3, as h shrinks");
        for (double h : new double[] {1.0, 0.1, 0.01, 0.001})
            System.out.println("   h = " + f4(h) + "   secant slope = " + f4(forward(x -> x * x, 3.0, h)));

        System.out.println("2. The rules, checked against a numerical slope (central, h = 1e-5)");
        String[] names = {"power:   (x³)' = 3x² at 2", "product: (x·sin x)' = sin x + x·cos x at 1", "chain:   (sin(x²))' = cos(x²)·2x at 1.5"};
        DoubleUnaryOperator[] fs = {x -> Math.pow(x, 3), x -> x * Math.sin(x), x -> Math.sin(x * x)};
        double[] exact = {3 * 2.0 * 2.0, Math.sin(1.0) + Math.cos(1.0), Math.cos(1.5 * 1.5) * 2 * 1.5};
        double[] at = {2.0, 1.0, 1.5};
        for (int i = 0; i < 3; i++)
            System.out.println("   rule " + f4(exact[i]) + "   numerical " + f4(central(fs[i], at[i], 1e-5)) + "   " + names[i]);

        System.out.println("3. Error of each formula for sin'(1) = cos(1)");
        System.out.println("   h        forward    central");
        for (double h = 1e-1; h > 1e-14; h /= 10) {
            double ef = Math.abs(forward(Math::sin, 1.0, h) - Math.cos(1.0));
            double ec = Math.abs(central(Math::sin, 1.0, h) - Math.cos(1.0));
            System.out.println("   " + e3(h) + "  " + e3(ef) + "    " + e3(ec));
        }
        System.out.println("4. (1.0 + 1e-17) - 1.0 = " + (1.0 + 1e-17 - 1.0));
    }
}
