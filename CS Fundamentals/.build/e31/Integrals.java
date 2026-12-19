import java.util.Locale;
import java.util.function.DoubleUnaryOperator;

public class Integrals {
    interface Rule { double apply(DoubleUnaryOperator f, double a, double b, int n); }

    // n strips of width h over [a, b]; each rule adds up f at chosen points times a weight.
    static double left(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n, sum = 0;
        for (int i = 0; i < n; i++) sum += f.applyAsDouble(a + i * h);           // left edge of each strip
        return sum * h;
    }

    static double midpoint(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n, sum = 0;
        for (int i = 0; i < n; i++) sum += f.applyAsDouble(a + (i + 0.5) * h);   // middle of each strip
        return sum * h;
    }

    static double trapezoid(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n;
        double sum = (f.applyAsDouble(a) + f.applyAsDouble(b)) / 2;              // ends count half
        for (int i = 1; i < n; i++) sum += f.applyAsDouble(a + i * h);
        return sum * h;
    }

    static double simpson(DoubleUnaryOperator f, double a, double b, int n) {
        if (n % 2 != 0) throw new IllegalArgumentException("Simpson needs an even number of strips, got " + n);
        double h = (b - a) / n;
        double sum = f.applyAsDouble(a) + f.applyAsDouble(b);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * f.applyAsDouble(a + i * h);   // 1 4 2 4 2 … 4 1
        return sum * h / 3;
    }

    static String e(double x) { return String.format(Locale.ROOT, "%.2e", x); }
    static String r(double x) { return String.format(Locale.ROOT, "%5.1f", x); }

    public static void main(String[] args) {
        System.out.println("Error of each rule for ∫ eˣ dx over [0, 1] (exactly e − 1), and how much it shrank when n grew 4×");
        System.out.println("   n     left            midpoint        trapezoid       Simpson");
        Rule[] rules = {Integrals::left, Integrals::midpoint, Integrals::trapezoid, Integrals::simpson};
        double[] previous = new double[4];
        for (int n = 4; n <= 1024; n *= 4) {
            StringBuilder row = new StringBuilder(String.format(Locale.ROOT, "%5d", n));
            for (int k = 0; k < 4; k++) {
                double err = Math.abs(rules[k].apply(Math::exp, 0.0, 1.0, n) - (Math.E - 1));
                row.append("  ").append(e(err)).append(n > 4 ? " ×" + r(previous[k] / err) : "       ");
                previous[k] = err;
            }
            System.out.println(row);
        }
        System.out.println("Simpson with just 2 strips on x³ over [0, 2]: " + simpson(x -> x * x * x, 0.0, 2.0, 2) + "   (exact: 4)");
        System.out.println("Accumulating cos from 0 to x gives sin x (the fundamental theorem):");
        for (double x : new double[] {0.5, 1.0, 2.0})
            System.out.println("   x = " + x + "   area = " + String.format(Locale.ROOT, "%.8f", simpson(Math::cos, 0.0, x, 100)) + "   sin x = " + String.format(Locale.ROOT, "%.8f", Math.sin(x)));
    }
}
