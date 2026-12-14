// How long after an outage starts does each page fire? Errors jump from 0 to errorRate at t = 0.
// A window of W minutes then holds errorRate * t / W of errors at minute t (until t = W),
// so a rule "rate over W > threshold" fires at t = W * threshold / errorRate.
public class DetectTime {
    static final double BUDGET = 0.001;                   // a 99.9% SLO

    // The short window crosses first, so the long window decides when the page fires.
    static String fireAfter(double errorRate, double longMin, double burn) {
        double threshold = burn * BUDGET;
        if (errorRate <= threshold) return "never";
        double minutes = longMin * threshold / errorRate;
        return minutes < 1 ? "%.0f s".formatted(minutes * 60) : "%.1f min".formatted(minutes);
    }

    public static void main(String[] args) {
        System.out.println("errors  burn   1h & 5m page   6h & 30m page");
        for (double rate : new double[] {1.0, 0.2, 0.05, 0.01, 0.008, 0.005}) {
            System.out.println("%5.1f%%  %4.0f   %12s   %13s".formatted(100 * rate, rate / BUDGET,
                fireAfter(rate, 60.0, 14.4), fireAfter(rate, 360.0, 6.0)));
        }
    }
}
