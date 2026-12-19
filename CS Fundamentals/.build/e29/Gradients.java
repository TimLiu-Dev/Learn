import java.util.Locale;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ToDoubleFunction;

public class Gradients {
    static String fmt(double v) { return String.format(Locale.ROOT, "%.6f", v + 0.0); }

    // Central difference: the slope of the line through (x - h, f(x - h)) and (x + h, f(x + h)).
    static double slope(DoubleUnaryOperator f, double x, double h) { return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h); }

    // Numerical gradient: nudge one coordinate at a time, keep the others fixed.
    static double[] numGrad(ToDoubleFunction<double[]> f, double[] p, double h) {
        double[] g = new double[p.length];
        for (int i = 0; i < p.length; i++) {
            double[] up = p.clone(), down = p.clone();
            up[i] += h;
            down[i] -= h;
            g[i] = (f.applyAsDouble(up) - f.applyAsDouble(down)) / (2 * h);
        }
        return g;
    }

    static double sigmoid(double z) { return 1 / (1 + Math.exp(-z)); }
    static double dot(double[] a, double[] b) { double s = 0; for (int i = 0; i < a.length; i++) s += a[i] * b[i]; return s; }

    public static void main(String[] args) {
        // 1. A derivative is a slope: f(x) = x^2 at x = 3 has slope 2x = 6.
        DoubleUnaryOperator sq = t -> t * t;
        for (double h : new double[] {0.1, 0.001})
            System.out.println("slope of x^2 at 3, h=" + h + ": forward " + fmt((sq.applyAsDouble(3 + h) - sq.applyAsDouble(3)) / h) + "  central " + fmt(slope(sq, 3.0, h)));

        // 2. Partial derivatives and the gradient: f(x, y) = x^2 y + 3y, so grad f = (2xy, x^2 + 3).
        ToDoubleFunction<double[]> f = q -> q[0] * q[0] * q[1] + 3 * q[1];
        double[] p = {2, 1};
        double[] g = numGrad(f, p, 1e-6);
        System.out.println("grad f at (2, 1): by hand (4, 7), numerically (" + fmt(g[0]) + ", " + fmt(g[1]) + ")");

        // 3. The gradient is the steepest way up: try a small step of length 0.001 in 8 directions.
        double len = Math.hypot(g[0], g[1]);
        System.out.println("direction (degrees)  rise in f   predicted grad·u * 0.001");
        for (int deg = 0; deg < 360; deg += 45) {
            double[] u = {Math.cos(Math.toRadians(deg)), Math.sin(Math.toRadians(deg))};
            double rise = f.applyAsDouble(new double[] {p[0] + 0.001 * u[0], p[1] + 0.001 * u[1]}) - f.applyAsDouble(p);
            System.out.println(String.format(Locale.ROOT, "%8d %18.6f %16.6f", deg, rise, 0.001 * (g[0] * u[0] + g[1] * u[1])));
        }
        System.out.println("gradient direction: " + fmt(Math.toDegrees(Math.atan2(g[1], g[0]))) + " degrees, rise "
            + fmt(f.applyAsDouble(new double[] {p[0] + 0.001 * g[0] / len, p[1] + 0.001 * g[1] / len}) - f.applyAsDouble(p)) + " ≈ 0.001 * |grad| = " + fmt(0.001 * len));

        // 4. The chain rule for one neuron: z = w·x + b, a = sigmoid(z), loss = (a - y)^2.
        //    dloss/dw = dloss/da * da/dz * dz/dw = 2(a - y) * a(1 - a) * x   (a vector, the same shape as w)
        double[] x = {1, 2, 3};
        double[] w = {0.5, -0.3, 0.8};
        double b = 0.1, y = 1.0;
        ToDoubleFunction<double[]> loss = ww -> { double a = sigmoid(dot(ww, x) + b); return (a - y) * (a - y); };
        double a = sigmoid(dot(w, x) + b);
        double upstream = 2 * (a - y) * a * (1 - a);           // one number: dloss/dz
        double[] byHand = new double[3];
        for (int i = 0; i < 3; i++) byHand[i] = upstream * x[i];  // times dz/dw = x
        double[] numeric = numGrad(loss, w, 1e-6);
        System.out.println("chain rule: (" + fmt(byHand[0]) + ", " + fmt(byHand[1]) + ", " + fmt(byHand[2]) + ")");
        System.out.println("numerical:  (" + fmt(numeric[0]) + ", " + fmt(numeric[1]) + ", " + fmt(numeric[2]) + ")");
    }
}
