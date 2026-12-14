import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    static final class Scaler {
        final double mean, sd;
        Scaler(double mean, double sd) { this.mean = mean; this.sd = sd; }

        double transform(double x) { throw new UnsupportedOperationException("TODO: (x - mean) / sd, or 0.0"); }

        static Scaler fit(double[] train) { throw new UnsupportedOperationException("TODO: mean and population sd"); }
    }

    // Scale both arrays with statistics learned from train alone. Returns {scaledTrain, scaledTest}.
    static double[][] scaleSplit(double[] train, double[] test) {
        double[] all = new double[train.length + test.length];
        System.arraycopy(train, 0, all, 0, train.length);
        System.arraycopy(test, 0, all, train.length, test.length);
        Scaler scaler = Scaler.fit(all);   // BUG: the test data leaks into the statistics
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
