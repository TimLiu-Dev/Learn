import java.util.*;

public class Practice {
    record TraceParent(String traceId, String parentId, boolean sampled) { }

    static boolean isLowerHex(String s) {
        return !s.isEmpty() && s.chars().allMatch(c -> (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }

    static TraceParent parse(String h) {
        if (h == null || h.length() < 55 || h.charAt(2) != '-' || h.charAt(35) != '-' || h.charAt(52) != '-') return null;
        String version = h.substring(0, 2);
        if (!isLowerHex(version) || version.equals("ff")) return null;
        if (version.equals("00") && h.length() != 55) return null;      // version 00 has exactly four fields
        if (h.length() > 55 && h.charAt(55) != '-') return null;        // a future version may add fields after a dash
        String traceId = h.substring(3, 35), parentId = h.substring(36, 52), flags = h.substring(53, 55);
        if (!isLowerHex(traceId) || !isLowerHex(parentId) || !isLowerHex(flags)) return null;
        if (traceId.chars().allMatch(c -> c == '0') || parentId.chars().allMatch(c -> c == '0')) return null;
        return new TraceParent(traceId, parentId, (Integer.parseInt(flags, 16) & 1) == 1);
    }

    static String child(TraceParent parent, String newSpanId) {
        return "00-" + parent.traceId() + "-" + newSpanId + "-" + (parent.sampled() ? "01" : "00");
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
