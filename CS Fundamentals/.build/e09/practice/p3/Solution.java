import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    static final class Scaler {
        final double mean, sd;
        Scaler(double mean, double sd) { this.mean = mean; this.sd = sd; }

        double transform(double x) { return sd == 0 ? 0.0 : (x - mean) / sd; }

        static Scaler fit(double[] train) {
            double mean = Arrays.stream(train).average().orElseThrow();
            double variance = Arrays.stream(train).map(x -> (x - mean) * (x - mean)).sum() / train.length;
            return new Scaler(mean, Math.sqrt(variance));
        }
    }

    // Scale both arrays with statistics learned from train alone. Returns {scaledTrain, scaledTest}.
    static double[][] scaleSplit(double[] train, double[] test) {
        Scaler scaler = Scaler.fit(train);   // fit on train only, then apply everywhere
        return new double[][] {Arrays.stream(train).map(scaler::transform).toArray(), Arrays.stream(test).map(scaler::transform).toArray()};
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    public static void main(String[] args) {
        check("fit learns the mean and population standard deviation", "5.0000 2.0000 2.0000", () -> {
            Scaler s = Scaler.fit(new double[] {2, 4, 4, 4, 5, 5, 7, 9});
            return f(s.mean) + " " + f(s.sd) + " " + f(s.transform(9));
        });
        check("a constant feature scales to zero, not NaN", "0.0000 0.0000", () -> {
            Scaler s = Scaler.fit(new double[] {3, 3, 3});
            return f(s.transform(3)) + " " + f(s.transform(10));
        });
        check("scaled training data has mean 0", "0.0000", () -> f(Math.abs(Arrays.stream(scaleSplit(new double[] {1, 2, 3, 10}, new double[] {500})[0]).average().orElseThrow())));
        check("the test set is scaled with training statistics only", "19.0000 0.0000", () -> {
            double[] t = scaleSplit(new double[] {0, 10}, new double[] {100, 5})[1];
            return f(t[0]) + " " + f(t[1]);
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
