import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class GradientDescent {
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    // Mean squared error of the line y = w*x + b over the data.
    static double mse(double[] xs, double[] ys, double w, double b) {
        double sum = 0;
        for (int i = 0; i < xs.length; i++) {
            double err = w * xs[i] + b - ys[i];
            sum += err * err;
        }
        return sum / xs.length;
    }

    public static void main(String[] args) {
        // 20 points on y = 3x + 2, plus noise in [-1, 1). Same seed, same data in Kotlin.
        Random rnd = new Random(42);
        double[] xs = new double[20], ys = new double[20];
        for (int i = 0; i < 20; i++) xs[i] = i * 0.5;
        for (int i = 0; i < 20; i++) ys[i] = 3 * xs[i] + 2 + (rnd.nextDouble() * 2 - 1);

        // Closed form for one feature: w = cov(x, y) / var(x), b = mean(y) - w * mean(x)
        double mx = 0, my = 0;
        for (int i = 0; i < 20; i++) { mx += xs[i]; my += ys[i]; }
        mx /= 20; my /= 20;
        double cov = 0, varX = 0;
        for (int i = 0; i < 20; i++) {
            cov += (xs[i] - mx) * (ys[i] - my);
            varX += (xs[i] - mx) * (xs[i] - mx);
        }
        double wStar = cov / varX, bStar = my - wStar * mx;
        System.out.println("closed form: w=" + f(wStar) + " b=" + f(bStar) + " mse=" + f(mse(xs, ys, wStar, bStar)));

        // Gradient descent: start at 0, step against the gradient of the MSE.
        double w = 0, b = 0, lr = 0.02;
        int n = xs.length;
        for (int step = 0; step <= 2000; step++) {
            if (Set.of(0, 1, 10, 100, 1000, 2000).contains(step))
                System.out.printf(Locale.ROOT, "step %4d: w=%s b=%s mse=%s%n", step, f(w), f(b), f(mse(xs, ys, w, b)));
            double dw = 0, db = 0;
            for (int i = 0; i < n; i++) {
                double err = w * xs[i] + b - ys[i];   // prediction minus truth
                dw += 2 * err * xs[i] / n;            // d(MSE)/dw
                db += 2 * err / n;                    // d(MSE)/db
            }
            w -= lr * dw;
            b -= lr * db;
        }
    }
}
