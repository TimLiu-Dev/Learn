import java.util.*;

public class Practice {
    record TraceParent(String traceId, String parentId, boolean sampled) { }

    // Too trusting: anything with four dash-separated parts gets in.
    static TraceParent parse(String header) {
        if (header == null) return null;
        String[] parts = header.split("-");
        if (parts.length < 4) return null;
        return new TraceParent(parts[1], parts[2], parts[3].equals("01"));
    }

    static String child(TraceParent parent, String newSpanId) {
        throw new UnsupportedOperationException("TODO: 00-traceid-newspanid-flags");
    }

    // CHECKS
    static final String T = "0af7651916cd43dd8448eb211c80319c", P = "b7ad6b7169203331";

    public static void main(String[] args) {
        check("the spec's example parses", new TraceParent(T, P, true), () -> parse("00-" + T + "-" + P + "-01"));
        check("not sampled", new TraceParent(T, P, false), () -> parse("00-" + T + "-" + P + "-00"));
        check("flags 03 has bit 0 set", true, () -> parse("00-" + T + "-" + P + "-03").sampled());
        check("flags 02 doesn't", false, () -> parse("00-" + T + "-" + P + "-02").sampled());
        check("uppercase hex is rejected", null, () -> parse("00-" + T.toUpperCase() + "-" + P + "-01"));
        check("an all-zero trace id is rejected", null, () -> parse("00-" + "0".repeat(32) + "-" + P + "-01"));
        check("an all-zero parent id is rejected", null, () -> parse("00-" + T + "-" + "0".repeat(16) + "-01"));
        check("a short header is rejected", null, () -> parse("00-" + T + "-" + P.substring(1) + "-01"));
        check("a missing header is rejected", null, () -> parse(null));
        check("ff is invalid", null, () -> parse("ff-" + T + "-" + P + "-01"));
        check("00 can't have extra fields", null, () -> parse("00-" + T + "-" + P + "-01-extra"));
        check("a future version is read with the 00 layout", new TraceParent(T, P, true), () -> parse("cc-" + T + "-" + P + "-01-what-comes-next"));
        check("but only if a dash follows", null, () -> parse("cc-" + T + "-" + P + "-01x"));
        check("the child keeps the trace and the sampling decision", "00-" + T + "-00f067aa0ba902b7-01",
                () -> child(new TraceParent(T, P, true), "00f067aa0ba902b7"));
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
