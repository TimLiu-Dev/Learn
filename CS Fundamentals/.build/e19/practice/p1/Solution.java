import java.util.*;

public class Practice {
    static final Map<String, String> parentOf = Map.of(
        "jvmMain", "commonMain",
        "wasmJsMain", "webMain",
        "jsMain", "webMain",
        "webMain", "commonMain",
        "iosArm64Main", "iosMain",
        "iosMain", "appleMain",
        "appleMain", "nativeMain",
        "nativeMain", "commonMain");

    /** The leaf and its ancestors, leaf first, ending with "commonMain". */
    static List<String> sourceSetsFor(String leaf) {
        List<String> chain = new ArrayList<>();
        for (String s = leaf; s != null; s = parentOf.get(s)) chain.add(s);
        return chain;
    }

    static List<String> missingActuals(Map<String, String> targets, Set<String> expects, Map<String, Set<String>> actuals) {
        List<String> missing = new ArrayList<>();
        targets.forEach((target, leaf) -> {
            Set<String> provided = new HashSet<>();
            for (String s : sourceSetsFor(leaf)) provided.addAll(actuals.getOrDefault(s, Set.of()));
            TreeSet<String> names = new TreeSet<>(expects);
            names.removeAll(provided);
            for (String n : names) missing.add(target + ": " + n);
        });
        return missing;
    }

    // CHECKS
    public static void main(String[] args) {
        Map<String, String> targets = new LinkedHashMap<>();
        targets.put("jvm", "jvmMain"); targets.put("wasmJs", "wasmJsMain"); targets.put("iosArm64", "iosArm64Main");
        check("iOS chain", List.of("iosArm64Main", "iosMain", "appleMain", "nativeMain", "commonMain"), () -> sourceSetsFor("iosArm64Main"));
        check("JVM chain", List.of("jvmMain", "commonMain"), () -> sourceSetsFor("jvmMain"));
        check("commonMain alone", List.of("commonMain"), () -> sourceSetsFor("commonMain"));
        check("one actual per target", List.of(), () -> missingActuals(targets, Set.of("newOrderId"),
            Map.of("jvmMain", Set.of("newOrderId"), "wasmJsMain", Set.of("newOrderId"), "iosArm64Main", Set.of("newOrderId"))));
        check("intermediate source sets count", List.of(), () -> missingActuals(targets, Set.of("newOrderId"),
            Map.of("jvmMain", Set.of("newOrderId"), "webMain", Set.of("newOrderId"), "appleMain", Set.of("newOrderId"))));
        check("missing per target, sorted", List.of("wasmJs: newOrderId", "iosArm64: newOrderId", "iosArm64: platformName"),
            () -> missingActuals(targets, Set.of("platformName", "newOrderId"),
                Map.of("jvmMain", Set.of("newOrderId", "platformName"), "wasmJsMain", Set.of("platformName"))));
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
