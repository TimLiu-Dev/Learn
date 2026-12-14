import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Practice {
    interface Handler { String handle(String feature, String input); }

    static final class StranglerRouter {
        private final Handler legacy;
        private final Handler modern;
        private final Set<String> migrated = new HashSet<>();
        private final Set<String> shadowed = new HashSet<>();
        final List<String> mismatches = new ArrayList<>();

        StranglerRouter(Handler legacy, Handler modern) { this.legacy = legacy; this.modern = modern; }

        void migrate(String feature) {
            shadowed.remove(feature);
            migrated.add(feature);
        }

        void shadow(String feature) { shadowed.add(feature); }

        String handle(String feature, String input) {
            if (migrated.contains(feature)) return modern.handle(feature, input);
            if (!shadowed.contains(feature)) return legacy.handle(feature, input);
            String old = legacy.handle(feature, input);
            String now = modern.handle(feature, input);
            if (!old.equals(now)) mismatches.add(feature + "(" + input + "): legacy=" + old + " modern=" + now);
            return old;                           // users still get the answer they always got
        }
    }

    // CHECKS
    static List<String> calls;
    static Handler legacy() { return (f, i) -> { calls.add("legacy " + f); return f.equals("search") ? i.toUpperCase() : "old " + f; }; }
    static Handler modern() { return (f, i) -> { calls.add("modern " + f); return f.equals("search") ? i.toUpperCase() + "!" : "new " + f; }; }

    public static void main(String[] args) {
        check("everything goes to legacy at first", "old lend [legacy lend]", () -> {
            calls = new ArrayList<>();
            StranglerRouter r = new StranglerRouter(legacy(), modern());
            return r.handle("lend", "C-1") + " " + calls;
        });
        check("a migrated feature goes to modern only", "new lend old fees [modern lend, legacy fees]", () -> {
            calls = new ArrayList<>();
            StranglerRouter r = new StranglerRouter(legacy(), modern());
            r.migrate("lend");
            return r.handle("lend", "C-1") + " " + r.handle("fees", "ada") + " " + calls;
        });
        check("shadowing answers with legacy and records the difference",
                "KINDRED [legacy search, modern search] [search(kindred): legacy=KINDRED modern=KINDRED!]", () -> {
            calls = new ArrayList<>();
            StranglerRouter r = new StranglerRouter(legacy(), modern());
            r.shadow("search");
            return r.handle("search", "kindred") + " " + calls + " " + r.mismatches;
        });
        check("matching answers record nothing", "[]", () -> {
            calls = new ArrayList<>();
            StranglerRouter r = new StranglerRouter(legacy(), legacy());
            r.shadow("lend");
            r.handle("lend", "C-1");
            return r.mismatches.toString();
        });
        check("migrating ends the shadowing", "KINDRED! [modern search] []", () -> {
            calls = new ArrayList<>();
            StranglerRouter r = new StranglerRouter(legacy(), modern());
            r.shadow("search");
            r.migrate("search");
            return r.handle("search", "kindred") + " " + calls + " " + r.mismatches;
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
