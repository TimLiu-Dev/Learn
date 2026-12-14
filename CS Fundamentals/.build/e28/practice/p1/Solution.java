import java.util.*;

public class Practice {
    enum Status { UNSET, ERROR, OK }

    static class Span {
        private final int attributeLimit;
        final Map<String, Object> attributes = new LinkedHashMap<>();
        int dropped = 0;
        Status status = Status.UNSET;
        String description = null;
        private boolean ended = false;

        Span(int attributeLimit) { this.attributeLimit = attributeLimit; }

        void setAttribute(String key, Object value) {
            if (ended) return;
            if (!attributes.containsKey(key) && attributes.size() >= attributeLimit) { dropped++; return; }
            attributes.put(key, value);       // overwriting an existing key never counts against the limit
        }

        void setStatus(Status code, String desc) {
            if (ended || code == Status.UNSET || status == Status.OK) return;
            status = code;
            description = code == Status.ERROR ? desc : null;
        }

        void end() { ended = true; }
    }

    // CHECKS
    public static void main(String[] args) {
        check("setting UNSET is ignored", "ERROR timeout", () -> {
            Span s = new Span(128); s.setStatus(Status.ERROR, "timeout"); s.setStatus(Status.UNSET, null);
            return s.status + " " + s.description;
        });
        check("OK is final", "OK null", () -> {
            Span s = new Span(128); s.setStatus(Status.OK, null); s.setStatus(Status.ERROR, "late failure");
            return s.status + " " + s.description;
        });
        check("a description is kept only with ERROR", null, () -> {
            Span s = new Span(128); s.setStatus(Status.OK, "all good"); return s.description;
        });
        check("nothing changes after end", "{http.response.status_code=200} UNSET", () -> {
            Span s = new Span(128); s.setAttribute("http.response.status_code", 200); s.end();
            s.setAttribute("late", true); s.setAttribute("http.response.status_code", 500); s.setStatus(Status.ERROR, "too late");
            return s.attributes + " " + s.status;
        });
        check("new keys beyond the limit are dropped and counted", "[a, b] 2", () -> {
            Span s = new Span(2); s.setAttribute("a", 1); s.setAttribute("b", 2); s.setAttribute("c", 3); s.setAttribute("d", 4);
            return s.attributes.keySet() + " " + s.dropped;
        });
        check("overwriting an existing key is allowed at the limit", "10 0", () -> {
            Span s = new Span(2); s.setAttribute("a", 1); s.setAttribute("b", 2); s.setAttribute("a", 10);
            return s.attributes.get("a") + " " + s.dropped;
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
