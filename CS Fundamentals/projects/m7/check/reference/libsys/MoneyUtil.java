package libsys;

public class MoneyUtil {

    /** Formats cents as dollars, e.g. 1234 -> "12.34", -5 -> "-0.05". */
    public static String fmt(long cents) {
        String sign = cents < 0 ? "-" : "";
        long a = Math.abs(cents);
        return sign + (a / 100) + "." + (a % 100 < 10 ? "0" : "") + (a % 100);
    }

    // old formatter, keep for the email templates
    public static String fmtDollars(double d) {
        return "$" + Math.round(d * 100) / 100.0;
    }
}
