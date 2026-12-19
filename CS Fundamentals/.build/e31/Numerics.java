import java.util.Locale;
import java.util.function.DoubleUnaryOperator;

public class Numerics {
    record Root(double x, int steps) {}

    static double derivative(DoubleUnaryOperator f, double x, double h) { return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h); }

    static double trapezoid(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n;
        double sum = (f.applyAsDouble(a) + f.applyAsDouble(b)) / 2;
        for (int i = 1; i < n; i++) sum += f.applyAsDouble(a + i * h);
        return sum * h;
    }

    static double simpson(DoubleUnaryOperator f, double a, double b, int n) {
        if (n <= 0 || n % 2 != 0) throw new IllegalArgumentException("Simpson needs an even number of strips, got " + n);
        double h = (b - a) / n;
        double sum = f.applyAsDouble(a) + f.applyAsDouble(b);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * f.applyAsDouble(a + i * h);
        return sum * h / 3;
    }

    static Root newton(DoubleUnaryOperator f, DoubleUnaryOperator df, double x0) {
        double x = x0;
        for (int step = 1; step <= 50; step++) {
            double slope = df.applyAsDouble(x);
            if (slope == 0.0) throw new ArithmeticException("flat tangent at x = " + x);
            double dx = f.applyAsDouble(x) / slope;
            x -= dx;
            if (Math.abs(dx) < 1e-12) return new Root(x, step);
        }
        throw new IllegalStateException("no convergence after 50 steps");
    }

    static final double LN2 = Math.log(2.0);

    // eˣ = 2ᵏ · eʳ with x = k·ln 2 + r and |r| ≤ ln2 / 2, then a short Taylor series for eʳ.
    static double exp(double x) {
        double k = Math.rint(x / LN2);
        double r = x - k * LN2;
        double term = 1, sum = 1;
        int n = 1;
        while (Math.abs(term) > 1e-17 * sum) { term *= r / n++; sum += term; }
        return Math.scalb(sum, (int) k);                          // times 2ᵏ, exactly
    }

    static String e(double x) { return String.format(Locale.ROOT, "%.2e", x); }
    static String o(double x) { return String.format(Locale.ROOT, "%.2f", x); }
    static int failures = 0;
    static void check(String name, boolean ok) { System.out.println((ok ? "PASS" : "FAIL") + " " + name); if (!ok) failures++; }

    public static void main(String[] args) {
        System.out.println("Table 1. derivative of eˣ at 1 (exactly e)");
        System.out.println("   h        error      order");
        double prev = 0, order = 0;
        for (int k = 1; k <= 4; k++) {
            double h = Math.pow(10.0, -k);
            double err = Math.abs(derivative(Math::exp, 1.0, h) - Math.E);
            if (k > 1) order = Math.log10(prev / err);
            System.out.println("   " + e(h) + "  " + e(err) + "  " + (k > 1 ? o(order) : "-"));
            prev = err;
        }
        check("central difference is order 2", Math.abs(order - 2) < 0.1);

        System.out.println("Table 2. ∫ 1/x over [1, 2] (exactly ln 2)");
        System.out.println("   n     trapezoid  order   Simpson    order");
        DoubleUnaryOperator f = x -> 1 / x;
        double pt = 0, ps = 0, ot = 0, os = 0;
        for (int n = 2; n <= 64; n *= 2) {
            double et = Math.abs(trapezoid(f, 1, 2, n) - Math.log(2.0));
            double es = Math.abs(simpson(f, 1, 2, n) - Math.log(2.0));
            if (n > 2) { ot = Math.log(pt / et) / Math.log(2.0); os = Math.log(ps / es) / Math.log(2.0); }
            System.out.println("   " + String.format(Locale.ROOT, "%3d", n) + "   " + e(et) + "   " + (n > 2 ? o(ot) : "-   ") + "    " + e(es) + "   " + (n > 2 ? o(os) : "-"));
            pt = et; ps = es;
        }
        check("trapezoid is order 2", Math.abs(ot - 2) < 0.1);
        check("Simpson is order 4", Math.abs(os - 4) < 0.2);

        System.out.println("Table 3. Newton for √10 from 3");
        double x = 3.0;
        for (int step = 1; step <= 5; step++) {
            x -= (x * x - 10) / (2 * x);
            System.out.println("   step " + step + "   error " + e(Math.abs(x - Math.sqrt(10.0))));
        }
        Root root = newton(v -> v * v - 10, v -> 2 * v, 3.0);
        check("newton finds √10 in " + root.steps() + " steps", Math.abs(root.x() - Math.sqrt(10.0)) < 1e-15 && root.steps() <= 6);

        System.out.println("Table 4. exp by range reduction + Taylor, relative error vs Math.exp");
        double worst = 0;
        for (double v : new double[] {-20.0, -1.0, 0.5, 1.0, 10.0, 50.0, 700.0}) {
            double rel = Math.abs(exp(v) - Math.exp(v)) / Math.exp(v);
            if (Math.abs(v) <= 50) worst = Math.max(worst, rel);
            System.out.println("   x = " + String.format(Locale.ROOT, "%6.1f", v) + "   " + e(rel));
        }
        check("exp is within 1e-14 for |x| <= 50", worst < 1e-14);
        System.out.println(failures == 0 ? "ALL PASS" : failures + " FAILED");
    }
}
