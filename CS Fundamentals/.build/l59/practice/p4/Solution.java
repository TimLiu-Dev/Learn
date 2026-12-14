import java.util.*;

public class Practice {
    record Window(long requests, long errors) { }

    enum Action { PAGE, TICKET, NONE }

    static double burnRate(Window w, double slo) {
        return w.requests() == 0 ? 0.0 : ((double) w.errors() / w.requests()) / (1 - slo);
    }

    static double budgetSpent(double burn, double windowHours, int periodDays) {
        return burn * windowHours / (periodDays * 24);
    }

    // Both windows must agree: the long one proves it matters, the short one proves it's still happening.
    static boolean both(Map<String, Window> windows, double slo, String longKey, String shortKey, double threshold) {
        return burnRate(windows.get(longKey), slo) > threshold && burnRate(windows.get(shortKey), slo) > threshold;
    }

    static Action decide(Map<String, Window> windows, double slo) {
        if (both(windows, slo, "1h", "5m", 14.4) || both(windows, slo, "6h", "30m", 6.0)) return Action.PAGE;
        if (both(windows, slo, "3d", "6h", 1.0)) return Action.TICKET;
        return Action.NONE;
    }

    // CHECKS
    static Map<String, Window> quiet() {
        Map<String, Window> w = new HashMap<>();
        w.put("5m", new Window(5_000, 0)); w.put("30m", new Window(30_000, 3)); w.put("1h", new Window(60_000, 6));
        w.put("6h", new Window(360_000, 36)); w.put("3d", new Window(4_320_000, 432));
        return w;
    }

    static boolean close(double a, double b) { return Math.abs(a - b) < 1e-9; }

    public static void main(String[] args) {
        double slo = 0.999;
        check("errors at exactly the budget burn at rate 1", true, () -> close(1.0, burnRate(new Window(100_000, 100), slo)));
        check("30 errors in 10,000 burn at rate 3", true, () -> close(3.0, burnRate(new Window(10_000, 30), slo)));
        check("a window with no requests burns nothing", 0.0, () -> burnRate(new Window(0, 0), slo));
        check("14.4 for 1 hour spends 2%", true, () -> close(0.02, budgetSpent(14.4, 1.0, 30)));
        check("36 for 1 hour spends 5%", true, () -> close(0.05, budgetSpent(36.0, 1.0, 30)));
        check("a sharp outage pages", Action.PAGE, () -> {
            Map<String, Window> w = quiet(); w.put("1h", new Window(60_000, 1_200)); w.put("5m", new Window(5_000, 1_000));
            return decide(w, slo);
        });
        check("after the fix the page stops though the hour still looks bad", Action.NONE, () -> {
            Map<String, Window> w = quiet(); w.put("1h", new Window(60_000, 1_200)); w.put("5m", new Window(5_000, 1));
            return decide(w, slo);
        });
        check("a slow leak pages through the 6 hour rule", Action.PAGE, () -> {
            Map<String, Window> w = quiet(); w.put("6h", new Window(360_000, 2_880)); w.put("30m", new Window(30_000, 240));
            return decide(w, slo);
        });
        check("a slow burn opens a ticket", Action.TICKET, () -> {
            Map<String, Window> w = quiet(); w.put("3d", new Window(4_320_000, 6_480)); w.put("6h", new Window(360_000, 540));
            return decide(w, slo);
        });
        check("normal traffic does nothing", Action.NONE, () -> decide(quiet(), slo));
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
