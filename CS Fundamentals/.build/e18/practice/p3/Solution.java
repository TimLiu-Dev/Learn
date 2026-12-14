import java.util.List;
import java.util.Objects;

public class Practice {
    record Jar(String path, long size, long modified) { }

    record Run(String jdk, String os, String arch, List<Jar> classPath, boolean compactHeaders) { }

    static String verdict(Run training, Run production) {
        if (!training.jdk().equals(production.jdk())) return "reject: different JDK";
        if (!training.os().equals(production.os()) || !training.arch().equals(production.arch())) return "reject: different platform";
        for (Jar j : production.classPath()) {
            if (!j.path().endsWith(".jar")) return "reject: directory on class path";
        }
        List<Jar> trained = training.classPath(), now = production.classPath();
        if (now.size() < trained.size()) return "reject: class path mismatch";
        for (int i = 0; i < trained.size(); i++) {
            if (!trained.get(i).path().equals(now.get(i).path())) return "reject: class path mismatch";
        }
        for (int i = 0; i < trained.size(); i++) {
            if (!trained.get(i).equals(now.get(i))) return "reject: jar changed: " + trained.get(i).path();
        }
        if (training.compactHeaders() != production.compactHeaders()) return "reject: flag mismatch";
        return "use";
    }

    // CHECKS
    public static void main(String[] args) {
        Jar app = new Jar("app.jar", 2444, 1000), lib = new Jar("lib.jar", 90_000, 900), extra = new Jar("metrics.jar", 5000, 1200);
        Run trained = new Run("26.0.1", "macos", "aarch64", List.of(app, lib), false);
        check("same setup", "use", () -> verdict(trained, trained));
        check("JDK update", "reject: different JDK", () -> verdict(trained, new Run("26.0.2", "macos", "aarch64", List.of(app, lib), false)));
        check("Linux x64", "reject: different platform", () -> verdict(trained, new Run("26.0.1", "linux", "x64", List.of(app, lib), false)));
        check("appended jar", "use", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(app, lib, extra), false)));
        check("prepended jar", "reject: class path mismatch", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(extra, app, lib), false)));
        check("dropped jar", "reject: class path mismatch", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(app), false)));
        check("directory", "reject: directory on class path", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(app, lib, new Jar("build/classes", 0, 0)), false)));
        check("rebuilt jar, same size", "reject: jar changed: app.jar", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(new Jar("app.jar", 2444, 2000), lib), false)));
        check("compact headers", "reject: flag mismatch", () -> verdict(trained, new Run("26.0.1", "macos", "aarch64", List.of(app, lib), true)));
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
