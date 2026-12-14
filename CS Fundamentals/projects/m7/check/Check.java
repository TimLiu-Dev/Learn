import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Golden-master checker for Mini project M7 · Legacy Rescue.
 *
 *   java check/Check.java <path-to-launcher> [--stage N] [--fuzz K]
 *
 * The launcher is your build/install/libbatch/bin/libbatch (from ./gradlew installDist).
 * Every check runs your program as `libbatch --today YYYY-MM-DD <file>` and compares its
 * stdout and exit code BYTE FOR BYTE with the reference legacy program in check/reference/,
 * which this checker compiles and runs itself. Stderr is ignored (that's where timing goes).
 *
 * The reference comes in variants: the legacy as it is, and with the two documented bug
 * fixes (MONEY: PAY parses exact cents; OVERDUE: a return on the due date is on time).
 * Stages 1-3 accept the legacy with any combination of those fixes, so you can characterise
 * first. Stage 4 requires both fixes and nothing else changed. Stage 5 adds a large input
 * with a time limit.
 *
 * --stage N runs stages 1..N. --fuzz K uses K generated inputs instead of 200.
 * On a failure the input, the expected and your output are saved under build/m7-check/.
 * JDK only, no libraries. Deterministic: generated inputs come from fixed seeds.
 */
public class Check {
    static final PrintStream OUT = System.out;
    static final int RUN_TIMEOUT_S = 90;
    static final int PERF_LIMIT_S = 20;
    static final String[] STAGE_NAMES = {"", "Builds, CLI and small inputs", "All provided inputs",
        "Generated inputs (golden master)", "The two bug fixes, nothing else changed", "Large input in time"};

    static Path checkDir, m7Dir, launcher, work, saveDir;
    static int fuzzCount = 200;
    static int passed = 0, failed = 0;
    static final Map<Integer, int[]> tally = new TreeMap<>();
    static ExecutorService pool;

    record Run(int exit, String out, String err, boolean timedOut, long millis) {}
    record Case(String name, String today, Path file) {}

    public static void main(String[] args) throws Exception {
        int maxStage = 5;
        String launcherArg = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--stage") && i + 1 < args.length) {
                maxStage = parseIntOr(args[++i], -1);
            } else if (args[i].equals("--fuzz") && i + 1 < args.length) {
                fuzzCount = parseIntOr(args[++i], -1);
            } else if (launcherArg == null) {
                launcherArg = args[i];
            }
        }
        if (launcherArg == null || maxStage < 1 || maxStage > 5 || fuzzCount < 1) {
            OUT.println("Usage: java check/Check.java <path-to-launcher> [--stage N] [--fuzz K]   (N = 1..5)");
            OUT.println("Example: java ../m7/check/Check.java build/install/libbatch/bin/libbatch --stage 1");
            System.exit(2);
        }
        launcher = Path.of(launcherArg).toAbsolutePath();
        if (!Files.isRegularFile(launcher)) {
            OUT.println("No launcher at " + launcher);
            OUT.println("Run ./gradlew installDist in your project first; it creates build/install/libbatch/bin/libbatch.");
            System.exit(2);
        }
        if (!Files.isExecutable(launcher)) {
            OUT.println(launcher + " is not executable. Pass the start script in bin/, not a jar.");
            System.exit(2);
        }
        checkDir = locateSelf();
        m7Dir = checkDir.getParent();
        if (!Files.isDirectory(checkDir.resolve("reference/libsys")) || !Files.isDirectory(m7Dir.resolve("golden/inputs"))) {
            OUT.println("Can't find check/reference/ and golden/inputs/ next to this checker (looked in " + m7Dir + ").");
            OUT.println("Run the checker from the course folder: java <course>/projects/m7/check/Check.java <launcher>");
            System.exit(2);
        }
        if (ToolProvider.getSystemJavaCompiler() == null) {
            OUT.println("This checker compiles the reference legacy program, so it needs a JDK (not a JRE) to run.");
            System.exit(2);
        }
        work = Files.createTempDirectory("m7-check");
        saveDir = Path.of("build", "m7-check").toAbsolutePath();
        pool = Executors.newFixedThreadPool(Math.max(2, Math.min(8, Runtime.getRuntime().availableProcessors() / 2)));
        OUT.println("Checking " + launcher + " (stages 1.." + maxStage + ")");
        try {
            for (int s = 1; s <= maxStage; s++) {
                OUT.println();
                OUT.println("Stage " + s + " · " + STAGE_NAMES[s]);
                switch (s) {
                    case 1 -> stage1();
                    case 2 -> stage2();
                    case 3 -> stage3();
                    case 4 -> stage4();
                    case 5 -> stage5();
                    default -> { }
                }
                int[] t = tally.getOrDefault(s, new int[2]);
                if (t[1] > 0) {
                    if (s < maxStage) {
                        OUT.println();
                        OUT.println("Stage " + s + " has failures, so later stages were not run. Fix these first.");
                    }
                    break;
                }
            }
        } finally {
            pool.shutdownNow();
            deleteTree(work);
        }
        OUT.println();
        OUT.println("Summary");
        for (var e : tally.entrySet()) {
            OUT.printf(Locale.ROOT, "  stage %d · %-42s %d passed, %d failed%n", e.getKey(), STAGE_NAMES[e.getKey()],
                    e.getValue()[0], e.getValue()[1]);
        }
        OUT.println(failed == 0 ? "ALL PASS" : failed + " check(s) failed. Saved inputs and outputs: " + saveDir);
        System.exit(failed == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ stages

    static void stage1() throws Exception {
        // CLI behaviour first: these are part of the golden master too.
        Path missing = work.resolve("no_such_file.csv");
        String[][] cli = {
            {},
            {"--today", "2025-13-01", missing.toString()},
            {"--today", "2025-03-31", missing.toString()},
            {"--verbose", "--today", "2025-03-31", missing.toString()},
        };
        String[] what = {"no arguments: usage line, exit 2", "bad --today value: error line, exit 2",
            "unreadable file: error line, exit 1", "unknown option: usage line, exit 2"};
        for (int i = 0; i < cli.length; i++) {
            Run got = runLearner(cli[i]);
            Run exp = Ref.run(Ref.ASIS, cli[i]);
            String label = "CLI · " + what[i];
            if (got.timedOut) {
                fail(1, label, "your program did not finish within " + RUN_TIMEOUT_S + " s.");
            } else if (got.exit == exp.exit && got.out.equals(exp.out)) {
                pass(1, label);
            } else {
                fail(1, label, "command: libbatch " + String.join(" ", cli[i]) + "\n"
                        + describeDifference(exp, got, null)
                        + "hint: the legacy's argument parsing is behaviour too. Read runBatch's loop over args.");
            }
        }
        List<Case> cases = providedCases();
        List<Case> small = cases.stream().filter(c -> c.name.startsWith("small_")).toList();
        compareCases(1, small, false);
    }

    static void stage2() throws Exception {
        compareCases(2, providedCases(), false);
    }

    static final Map<String, Run> learnerCache = new HashMap<>();

    static void stage3() throws Exception {
        List<Case> cases = fuzzCases();
        compareBatch(3, cases, false, "generated inputs");
    }

    static void stage4() throws Exception {
        Case money = writeCase("fix_money.csv", MONEY_CASE);
        Case overdue = writeCase("fix_overdue.csv", OVERDUE_CASE);
        checkFix(money, "MONEY fix · PAY credits exactly the amount paid (4.35 is 435 cents)",
                "PAY turns the amount into cents with (long) (Double.parseDouble(amt) * 100). 4.35 * 100 is "
                + "434.99999999999994 as a double, and the cast truncates it to 434. Parse the decimal exactly "
                + "(the legacy already has an exact parser: WAIVE uses it), and pin it with a unit test first.");
        checkFix(overdue, "OVERDUE fix · returned or lost ON the due date is on time; one day after is 1 day late",
                "RETURN and LOST count days late as daysBetween(due, date) + 1. The comment above says items "
                + "returned on the due date are not charged, and REPORT OVERDUE counts without the + 1. The fix "
                + "is in two places because the rule was copy-pasted: one rule, one place.");
        List<Case> all = new ArrayList<>(providedCases());
        all.addAll(fuzzCases());
        compareBatch(4, all, true, "provided + generated inputs with both fixes");
    }

    static void stage5() throws Exception {
        Path big = work.resolve("large.csv");
        Files.writeString(big, Gen.generate(5005, 2000, 50000));
        String today = todayOf(big);
        long reports = Files.readAllLines(big).stream().filter(l -> l.endsWith(",REPORT,ACTIVITY")).count();
        String label = "large input (2,000 members, 50,000 events, " + reports + " activity reports) in under "
                + PERF_LIMIT_S + " s";
        Run got = runLearner(new String[] {"--today", today, big.toString()}, PERF_LIMIT_S);
        if (got.timedOut) {
            long t0 = System.nanoTime();
            Ref.run(Ref.FIXED_FAST, new String[] {"--today", today, big.toString()});
            long refMs = (System.nanoTime() - t0) / 1_000_000;
            fail(5, label, "your program was stopped after " + PERF_LIMIT_S + " s. A refactored reference takes "
                    + refMs + " ms here (in-process, no JVM start).\n"
                    + "hint: profile it (L24): run it on the large file and take a few jstack dumps or use a profiler. "
                    + "Look for work that grows with members x history. The fix is a refactor: same output, "
                    + "a different algorithm. Saved the input as " + save("large.csv", Files.readString(big)));
            return;
        }
        Run exp = Ref.run(Ref.FIXED_FAST, new String[] {"--today", today, big.toString()});
        if (got.exit == exp.exit && got.out.equals(exp.out)) {
            pass(5, label + " · took " + got.millis + " ms");
        } else {
            fail(5, label, describeDifference(exp, got, null) + hint(exp, got, true)
                    + "saved: " + saveTriple(new Case("large.csv", today, big), exp, got));
        }
    }

    // ------------------------------------------------------------------ comparisons

    static void compareCases(int stage, List<Case> cases, boolean fixedOnly) throws Exception {
        Map<Case, Future<Run>> futures = startAll(cases);
        for (Case c : cases) {
            Run got = futures.get(c).get();
            Verdict v = judge(c, got, fixedOnly);
            String label = c.name + " (--today " + c.today + ")";
            if (v.ok) {
                pass(stage, label + (v.variant.equals(Ref.ASIS) ? "" : " · matches the legacy " + Ref.describe(v.variant)));
            } else {
                fail(stage, label, v.message);
            }
        }
    }

    static void compareBatch(int stage, List<Case> cases, boolean fixedOnly, String what) throws Exception {
        Map<Case, Future<Run>> futures = startAll(cases);
        int ok = 0;
        List<String> bad = new ArrayList<>();
        String firstMessage = null;
        Map<String, Integer> variants = new TreeMap<>();
        for (Case c : cases) {
            Run got = futures.get(c).get();
            Verdict v = judge(c, got, fixedOnly);
            if (v.ok) {
                ok++;
                variants.merge(v.variant, 1, Integer::sum);
            } else {
                bad.add(c.name);
                if (firstMessage == null) {
                    firstMessage = c.name + " (--today " + c.today + ")\n" + v.message;
                }
            }
        }
        String label = cases.size() + " " + what + " identical";
        if (bad.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (var e : variants.entrySet()) {
                sb.append(sb.length() == 0 ? " · " : ", ").append(e.getValue()).append(" match the legacy ")
                        .append(Ref.describe(e.getKey()));
            }
            pass(stage, label + sb);
        } else {
            fail(stage, label, ok + " of " + cases.size() + " identical; differing: "
                    + String.join(", ", bad.subList(0, Math.min(8, bad.size()))) + (bad.size() > 8 ? ", …" : "")
                    + "\nFirst difference, in " + firstMessage);
        }
    }

    record Verdict(boolean ok, String variant, String message) {}

    static Verdict judge(Case c, Run got, boolean fixedOnly) throws Exception {
        String[] args = {"--today", c.today, c.file.toString()};
        if (got.timedOut) {
            return new Verdict(false, null, "your program did not finish within " + RUN_TIMEOUT_S + " s."
                    + " saved: " + save(c.name, Files.readString(c.file)));
        }
        List<String> order = fixedOnly ? List.of(Ref.FIXED) : List.of(Ref.ASIS, Ref.FIXED, Ref.MONEY, Ref.OVERDUE);
        for (String variant : order) {
            Run exp = Ref.run(variant, args);
            if (exp.exit == got.exit && exp.out.equals(got.out)) {
                return new Verdict(true, variant, null);
            }
        }
        // Report against the closest variant: the one that agrees with you for the most lines.
        String best = order.get(0);
        int bestPrefix = -1;
        for (String variant : order) {
            int p = commonPrefix(lines(Ref.run(variant, args).out), lines(got.out));
            if (p > bestPrefix) {
                bestPrefix = p;
                best = variant;
            }
        }
        Run exp = Ref.run(best, args);
        String msg = (order.size() > 1 ? "closest reference: legacy " + Ref.describe(best) + "\n" : "")
                + describeDifference(exp, got, c) + hint(exp, got, fixedOnly)
                + (fixedOnly ? fixedOnlyNote(args, got) : "")
                + "saved: " + saveTriple(c, exp, got);
        return new Verdict(false, best, msg);
    }

    static String fixedOnlyNote(String[] args, Run got) throws Exception {
        for (String v : List.of(Ref.ASIS, Ref.MONEY, Ref.OVERDUE)) {
            Run r = Ref.run(v, args);
            if (r.exit == got.exit && r.out.equals(got.out)) {
                return "note: your output is exactly the legacy " + Ref.describe(v) + ". Stage 4 wants both fixes.\n";
            }
        }
        return "";
    }

    static void checkFix(Case c, String label, String hintText) throws Exception {
        Run got = runLearner(new String[] {"--today", c.today, c.file.toString()});
        Run exp = Ref.run(Ref.FIXED, new String[] {"--today", c.today, c.file.toString()});
        if (!got.timedOut && got.exit == exp.exit && got.out.equals(exp.out)) {
            pass(4, label);
            return;
        }
        String which = "";
        for (String v : List.of(Ref.ASIS, Ref.MONEY, Ref.OVERDUE)) {
            Run r = Ref.run(v, new String[] {"--today", c.today, c.file.toString()});
            if (r.exit == got.exit && r.out.equals(got.out)) {
                which = "note: this is exactly what the legacy " + Ref.describe(v) + " prints.\n";
                break;
            }
        }
        fail(4, label, "input:\n" + indent(Files.readString(c.file), "      ") + describeDifference(exp, got, c) + which
                + "hint: " + hintText + "\n"
                + "Make the fix its own commit (and PR), after a test that fails without it: a behaviour change, "
                + "never mixed with a refactor. Then re-approve your golden files and review that diff.\n"
                + "saved: " + saveTriple(c, exp, got));
    }

    // ------------------------------------------------------------------ messages

    static String describeDifference(Run exp, Run got, Case c) {
        StringBuilder sb = new StringBuilder();
        if (got.timedOut) {
            return "your program did not finish in time.\n";
        }
        List<String> e = lines(exp.out);
        List<String> g = lines(got.out);
        int p = commonPrefix(e, g);
        if (p < e.size() || p < g.size()) {
            sb.append("first difference at output line ").append(p + 1).append(":\n");
            sb.append("      expected: ").append(p < e.size() ? quote(e.get(p)) : "(no more lines)").append('\n');
            sb.append("      got:      ").append(p < g.size() ? quote(g.get(p)) : "(no more lines)").append('\n');
            if (p > 0) {
                sb.append("      lines before it (identical):\n");
                for (int i = Math.max(0, p - 3); i < p; i++) {
                    sb.append("        ").append(i + 1).append(": ").append(e.get(i)).append('\n');
                }
            }
            if (c != null) {
                String src = sourceLineFor(c, e, p);
                if (src != null) {
                    sb.append("      probably from input ").append(src).append('\n');
                }
            }
        }
        if (exp.exit != got.exit) {
            sb.append("exit code: expected ").append(exp.exit).append(", got ").append(got.exit).append('\n');
        }
        if (!got.err.isBlank() && (got.err.contains("Exception") || got.err.contains("Error"))) {
            sb.append("your stderr (last lines):\n").append(indent(tail(got.err, 8), "      "));
        }
        return sb.toString();
    }

    /** Best effort: map an output line back to the input line that printed it. */
    static String sourceLineFor(Case c, List<String> expLines, int p) {
        try {
            List<String> in = Files.readAllLines(c.file);
            if (p < expLines.size()) {
                String l = expLines.get(p);
                if (l.startsWith("ERR line ")) {
                    int n = Integer.parseInt(l.substring(9, l.indexOf(':')));
                    return "line " + n + ": " + in.get(n - 1);
                }
            }
            // count event outputs: each OK/ERR/BILL total/REPORT/STATEMENT header starts one input line's output
            int events = 0;
            for (int i = 0; i <= Math.min(p, expLines.size() - 1); i++) {
                String l = expLines.get(i);
                if (l.startsWith("OK ") || l.startsWith("ERR ") || l.startsWith("REPORT ") || l.startsWith("STATEMENT ")
                        || l.matches("BILL \\d{4}-\\d{2} members.*")) {
                    events++;
                }
            }
            String last = p < expLines.size() ? expLines.get(p) : "";
            boolean inBill = last.startsWith("BILL ") || last.startsWith("SUSPEND ");
            if (inBill) {
                events++; // the BILL summary line comes after the member lines
            }
            int seen = 0;
            for (int i = 0; i < in.size(); i++) {
                String t = in.get(i).trim();
                if (t.isEmpty() || t.startsWith("#")) {
                    continue;
                }
                if (++seen == events) {
                    return "line " + (i + 1) + ": " + in.get(i);
                }
            }
        } catch (Exception ignored) {
            // a hint is optional
        }
        return null;
    }

    static String hint(Run exp, Run got, boolean fixedOnly) {
        List<String> e = lines(exp.out);
        List<String> g = lines(got.out);
        int p = commonPrefix(e, g);
        String el = p < e.size() ? e.get(p) : "";
        String gl = p < g.size() ? g.get(p) : "";
        String section = "";
        for (int i = Math.min(p, e.size() - 1); i >= 0; i--) {
            String l = e.get(i);
            if (!l.startsWith("  ")) {
                section = l;
                break;
            }
        }
        String h;
        if (gl.startsWith("elapsed ") || el.startsWith("elapsed ")) {
            h = "the legacy printed its run time (\"elapsed N ms\") on stdout, which changes every run, so no golden "
                    + "master can pin it. The reference sends it to stderr: move it there (Milestone 1).";
        } else if (el.startsWith("Run date:")) {
            h = "\"Run date\" must be the --today date. Something still reads the system clock (new Date(), "
                    + "LocalDate.now(), Clock.systemDefaultZone()). Route every clock read through the --today seam (Milestone 1).";
        } else if (el.startsWith("loans open")) {
            h = "the summary counts overdue loans as of --today. If yours uses the system clock, the count drifts "
                    + "with the real date. Find the last LocalDate.now() and pass today in instead.";
        } else if (el.startsWith("OK pay") || gl.startsWith("OK pay")) {
            h = "a PAY line differs. The legacy turns the amount into cents with a double (see stage 4); before the "
                    + "money fix you must reproduce that exactly, after it you must not.";
        } else if (el.startsWith("OK join") && gl.startsWith("OK join")) {
            h = "the first-month fee differs. The comment says \"rounded to the nearest cent\" but the code "
                    + "truncates (integer division: fee * daysLeft / daysInMonth). The golden master pins what the "
                    + "code does, not what the comment says.";
        } else if ((el.startsWith("OK return") || el.startsWith("OK lost")) && (gl.startsWith("OK return") || gl.startsWith("OK lost"))) {
            h = "a fine differs. Check the days-late count (stage 4 changes it on purpose), the daily rate per plan "
                    + "(STUDENT and SENIOR pay 0.10, others 0.25) and the 5.00 cap per loan.";
        } else if (el.contains("renew") || gl.contains("renew")) {
            h = "a renewal differs. The legacy's nested ifs check: member, loan, owner, suspended, overdue (date after "
                    + "due), then the limit, which is 2, but 3 for FAMILY. New due date = renewal date + loan days.";
        } else if (section.startsWith("REPORT OVERDUE")) {
            h = "REPORT OVERDUE sorts by days late, biggest first, with a stable sort: equal lateness keeps the "
                    + "order the loans were made in. Sorting ascending and then reversing flips the ties.";
        } else if (section.startsWith("REPORT BALANCES")) {
            h = "REPORT BALANCES lists non-zero balances, biggest debt first, ties by member id (String order).";
        } else if (section.startsWith("REPORT ACTIVITY")) {
            h = "REPORT ACTIVITY re-reads the raw history lines with a naive split(\",\"): no trimming, case "
                    + "sensitive, quotes not handled. \" BORROW\" or \"borrow\" lines are processed but not counted. "
                    + "A faster version must keep those quirks.";
        } else if (section.startsWith("STATEMENT")) {
            h = "STATEMENT orders a member's loans by the string due + item (a TreeMap key), so B10 sorts before B9.";
        } else if (el.startsWith("ERR") || gl.startsWith("ERR")) {
            h = "an error line differs. Errors are behaviour: the same checks, in the same order, with the same "
                    + "words. Compare the legacy branch for this command line by line.";
        } else if (el.startsWith("BILL") || el.startsWith("SUSPEND") || gl.startsWith("BILL")) {
            h = "billing differs. BILL skips members who left and members who joined in the billed month, charges in "
                    + "join order, and suspends above 25.00 owed.";
        } else if (p >= g.size()) {
            h = "your output stopped early. Did it crash? Look at your stderr.";
        } else {
            h = "compare the two lines above; the saved files let you diff the whole output (diff expected actual).";
        }
        return "hint: " + h + "\n";
    }

    // ------------------------------------------------------------------ cases

    static List<Case> provided;

    static List<Case> providedCases() throws IOException {
        if (provided == null) {
            List<Case> list = new ArrayList<>();
            try (Stream<Path> s = Files.list(m7Dir.resolve("golden/inputs"))) {
                for (Path p : s.filter(x -> x.toString().endsWith(".csv")).sorted(Comparator.comparing(Path::toString)).toList()) {
                    Path copy = work.resolve(p.getFileName().toString());
                    Files.copy(p, copy);
                    list.add(new Case(p.getFileName().toString(), todayOf(copy), copy));
                }
            }
            provided = list;
        }
        return provided;
    }

    static List<Case> fuzz;

    static List<Case> fuzzCases() throws IOException {
        if (fuzz == null) {
            List<Case> list = new ArrayList<>();
            for (int seed = 1; seed <= fuzzCount; seed++) {
                String name = String.format(Locale.ROOT, "fuzz_%03d.csv", seed);
                Path p = work.resolve(name);
                Files.writeString(p, Gen.fuzz(seed));
                list.add(new Case(name, todayOf(p), p));
            }
            fuzz = list;
        }
        return fuzz;
    }

    static Case writeCase(String name, String text) throws IOException {
        Path p = work.resolve(name);
        Files.writeString(p, text);
        return new Case(name, todayOf(p), p);
    }

    static String todayOf(Path p) throws IOException {
        String first = Files.readAllLines(p).get(0);
        if (!first.startsWith("# --today ")) {
            throw new IllegalStateException(p + " must start with '# --today YYYY-MM-DD'");
        }
        return first.substring("# --today ".length()).trim();
    }

    static final String MONEY_CASE = """
            # --today 2025-03-31
            2025-01-02,JOIN,Q1,Quinn Walsh,STANDARD
            2025-01-02,JOIN,Q2,Uma Kim,STUDENT
            2025-01-03,PAY,Q1,4.35
            2025-01-03,PAY,Q1,0.29
            2025-01-03,PAY,Q2,1.15
            2025-01-03,PAY,Q2,16.10
            2025-01-03,PAY,Q2,0.5
            2025-01-03,PAY,Q2,7
            """;

    static final String OVERDUE_CASE = """
            # --today 2025-03-31
            2025-01-02,JOIN,Q1,Quinn Walsh,STANDARD
            2025-01-02,JOIN,Q2,Uma Kim,STUDENT
            2025-01-04,BORROW,Q1,R1,On The Day
            2025-01-04,BORROW,Q1,R2,One Day Late
            2025-01-04,BORROW,Q1,R3,Day Before
            2025-01-04,BORROW,Q2,R4,Lost On The Day
            2025-01-04,BORROW,Q2,R5,Lost Day After
            2025-01-24,RETURN,Q1,R3
            2025-01-25,RETURN,Q1,R1
            2025-01-26,RETURN,Q1,R2
            2025-01-18,LOST,Q2,R4
            2025-01-19,LOST,Q2,R5
            """;

    // ------------------------------------------------------------------ running the learner

    static Map<Case, Future<Run>> startAll(List<Case> cases) {
        Map<Case, Future<Run>> m = new LinkedHashMap<>();
        for (Case c : cases) {
            String key = c.file.toString();
            synchronized (learnerCache) {
                Run cached = learnerCache.get(key);
                if (cached != null) {
                    m.put(c, java.util.concurrent.CompletableFuture.completedFuture(cached));
                    continue;
                }
            }
            m.put(c, pool.submit(() -> {
                Run r = runLearner(new String[] {"--today", c.today, c.file.toString()});
                synchronized (learnerCache) {
                    learnerCache.put(key, r);
                }
                return r;
            }));
        }
        return m;
    }

    static Run runLearner(String[] args) throws Exception {
        return runLearner(args, RUN_TIMEOUT_S);
    }

    static Run runLearner(String[] args, int timeoutS) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(launcher.toString());
        cmd.addAll(List.of(args));
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(work.toFile());
        Path errFile = Files.createTempFile(work, "stderr", ".txt");
        pb.redirectError(errFile.toFile());
        long t0 = System.nanoTime();
        Process proc = pb.start();
        proc.getOutputStream().close();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        Thread reader = new Thread(() -> {
            try (InputStream in = proc.getInputStream()) {
                in.transferTo(buf);
            } catch (IOException ignored) {
                // process killed
            }
        });
        reader.start();
        boolean done = proc.waitFor(timeoutS, TimeUnit.SECONDS);
        if (!done) {
            proc.descendants().forEach(ProcessHandle::destroyForcibly);
            proc.destroyForcibly();
            proc.waitFor(10, TimeUnit.SECONDS);
        }
        reader.join(10_000);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        String err = Files.readString(errFile, StandardCharsets.UTF_8);
        Files.deleteIfExists(errFile);
        return new Run(done ? proc.exitValue() : -1, buf.toString(StandardCharsets.UTF_8), err, !done, ms);
    }

    // ------------------------------------------------------------------ the reference legacy program

    /**
     * Compiles check/reference/libsys (the legacy with its --today seam finished) in variants made by
     * exact text patches, and runs it in-process: a fresh class loader per run resets its static state.
     */
    static final class Ref {
        static final String ASIS = "as is";
        static final String MONEY = "money";
        static final String OVERDUE = "overdue";
        static final String FIXED = "money+overdue";
        static final String FIXED_FAST = "money+overdue+fast";
        static final Map<String, Path> compiled = new HashMap<>();
        static final Map<String, Run> cache = new HashMap<>();

        static String describe(String variant) {
            return switch (variant) {
                case ASIS -> "as is (both bugs)";
                case MONEY -> "with the money fix only";
                case OVERDUE -> "with the overdue fix only";
                case FIXED -> "with both fixes";
                default -> variant;
            };
        }

        static final String[][] MONEY_PATCH = {{
            "long cents = (long) (Double.parseDouble(amt) * 100);",
            "long cents = parseCents(amt);"}};
        static final String[][] OVERDUE_PATCH = {{
            "long late = DateUtil.daysBetween(loan.dueDate(), d) + 1;",
            "long late = DateUtil.daysBetween(loan.dueDate(), d);"}};
        static final String[][] FAST_PATCH = {{
            """
                    for (Member m : members) {
                        int borrows = 0;
                        int returns = 0;
                        int renewals = 0;
                        for (String h : history) {
                            String[] p = CsvUtil.split(h);
                            if (p.length > 2 && p[2].equals(m.id)) {
                                if (p[1].equals("BORROW")) {
                                    borrows++;
                                } else if (p[1].equals("RETURN")) {
                                    returns++;
                                } else if (p[1].equals("RENEW")) {
                                    renewals++;
                                }
                            }
                        }
            """,
            """
                    java.util.HashMap<String, int[]> counts = new java.util.HashMap<String, int[]>();
                    for (String h : history) {
                        String[] p = CsvUtil.split(h);
                        if (p.length > 2) {
                            int[] c = counts.computeIfAbsent(p[2], k -> new int[3]);
                            if (p[1].equals("BORROW")) {
                                c[0]++;
                            } else if (p[1].equals("RETURN")) {
                                c[1]++;
                            } else if (p[1].equals("RENEW")) {
                                c[2]++;
                            }
                        }
                    }
                    for (Member m : members) {
                        int[] c = counts.getOrDefault(m.id, new int[3]);
                        int borrows = c[0];
                        int returns = c[1];
                        int renewals = c[2];
            """}};

        static Path classes(String variant) throws IOException {
            Path dir = compiled.get(variant);
            if (dir != null) {
                return dir;
            }
            List<String[][]> patches = new ArrayList<>();
            if (variant.contains("money")) patches.add(MONEY_PATCH);
            if (variant.contains("overdue")) patches.add(OVERDUE_PATCH);
            if (variant.contains("fast")) patches.add(FAST_PATCH);
            Path src = work.resolve("ref-src-" + compiled.size());
            Path out = work.resolve("ref-classes-" + compiled.size());
            Files.createDirectories(src.resolve("libsys"));
            Files.createDirectories(out);
            List<String> files = new ArrayList<>();
            try (Stream<Path> s = Files.list(checkDir.resolve("reference/libsys"))) {
                for (Path p : s.filter(x -> x.toString().endsWith(".java")).toList()) {
                    String text = Files.readString(p);
                    if (p.getFileName().toString().equals("LibrarySystem.java")) {
                        for (String[][] patch : patches) {
                            for (String[] rep : patch) {
                                if (!text.contains(rep[0])) {
                                    throw new IllegalStateException("check/reference was edited: patch target not found:\n" + rep[0]);
                                }
                                text = text.replace(rep[0], rep[1]);
                            }
                        }
                    }
                    Path dest = src.resolve("libsys").resolve(p.getFileName());
                    Files.writeString(dest, text);
                    files.add(dest.toString());
                }
            }
            JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
            List<String> argv = new ArrayList<>(List.of("-nowarn", "-proc:none", "-encoding", "UTF-8", "-d", out.toString()));
            argv.addAll(files);
            ByteArrayOutputStream diag = new ByteArrayOutputStream();
            int rc = javac.run(null, diag, diag, argv.toArray(new String[0]));
            if (rc != 0) {
                throw new IllegalStateException("could not compile check/reference:\n" + diag);
            }
            compiled.put(variant, out);
            return out;
        }

        static Run run(String variant, String[] args) throws Exception {
            String key = variant + "\u0000" + String.join("\u0000", args);
            Run cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
            Path dir = classes(variant);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            PrintStream oldOut = System.out;
            PrintStream oldErr = System.err;
            int rc;
            long t0 = System.nanoTime();
            synchronized (Ref.class) {
                try (URLClassLoader loader = new URLClassLoader(new URL[] {dir.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
                     PrintStream capture = new PrintStream(buf, true, StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    System.setErr(new PrintStream(OutputStream.nullOutputStream()));
                    Class<?> c = Class.forName("libsys.LibrarySystem", true, loader);
                    Object inst = c.getMethod("getInstance").invoke(null);
                    rc = (int) c.getMethod("runBatch", String[].class).invoke(inst, (Object) args);
                } catch (InvocationTargetException e) {
                    throw new IllegalStateException("the reference legacy program crashed", e.getCause());
                } finally {
                    System.setOut(oldOut);
                    System.setErr(oldErr);
                }
            }
            Run r = new Run(rc, buf.toString(StandardCharsets.UTF_8), "", false, (System.nanoTime() - t0) / 1_000_000);
            cache.put(key, r);
            return r;
        }
    }

    // ------------------------------------------------------------------ helpers

    static void pass(int stage, String label) {
        passed++;
        tally.computeIfAbsent(stage, k -> new int[2])[0]++;
        OUT.println("PASS stage " + stage + " · " + label);
    }

    static void fail(int stage, String label, String message) {
        failed++;
        tally.computeIfAbsent(stage, k -> new int[2])[1]++;
        OUT.println("FAIL stage " + stage + " · " + label);
        OUT.print(indent(message.endsWith("\n") ? message : message + "\n", "    "));
    }

    static String saveTriple(Case c, Run exp, Run got) {
        try {
            String base = c.name.replaceAll("\\.csv$", "");
            save(c.name, Files.readString(c.file));
            save(base + ".expected.out", exp.out);
            save(base + ".actual.out", got.out);
            return saveDir.resolve(c.name) + " (+ " + base + ".expected.out, " + base + ".actual.out)\n";
        } catch (IOException e) {
            return "(could not save: " + e.getMessage() + ")\n";
        }
    }

    static String save(String name, String text) throws IOException {
        Files.createDirectories(saveDir);
        Path p = saveDir.resolve(name);
        Files.writeString(p, text);
        return p.toString();
    }

    static List<String> lines(String s) {
        List<String> l = new ArrayList<>(List.of(s.split("\n", -1)));
        if (!l.isEmpty() && l.get(l.size() - 1).isEmpty()) {
            l.remove(l.size() - 1);
        }
        return l;
    }

    static int commonPrefix(List<String> a, List<String> b) {
        int i = 0;
        while (i < a.size() && i < b.size() && a.get(i).equals(b.get(i))) {
            i++;
        }
        return i;
    }

    static String quote(String s) {
        String shown = s.replace("\r", "\\r").replace("\t", "\\t");
        return "\"" + shown + "\"";
    }

    static String indent(String s, String pad) {
        StringBuilder sb = new StringBuilder();
        for (String l : lines(s)) {
            sb.append(pad).append(l).append('\n');
        }
        return sb.toString();
    }

    static String tail(String s, int n) {
        List<String> l = lines(s);
        return String.join("\n", l.subList(Math.max(0, l.size() - n), l.size())) + "\n";
    }

    static int parseIntOr(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static Path locateSelf() {
        String src = System.getProperty("jdk.launcher.sourcefile");
        if (src != null) {
            return Path.of(src).toAbsolutePath().getParent();
        }
        try {
            return Path.of(Check.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        } catch (Exception e) {
            return Path.of("check").toAbsolutePath();
        }
    }

    static void deleteTree(Path root) {
        try (Stream<Path> s = Files.walk(root)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) {
            // temp folder; the OS cleans it eventually
        }
    }

// GEN-BEGIN (spliced from tools/GenEvents.java; do not edit here)
    static final class Gen {
        static final String[] FIRST = {"Ada", "Bob", "Chen", "Dita", "Emeka", "Fatima", "Goran", "Hana", "Ivan",
            "Jo", "Kofi", "Lena", "Mateo", "Nia", "Omar", "Priya", "Quinn", "Rosa", "Sven", "Tomasz", "Uma",
            "Vera", "Wei", "Yusuf", "Zara"};
        static final String[] LAST = {"Lovelace", "Stone", "Okafor", "Novak", "Haddad", "Silva", "Kim", "Brown",
            "Garcia", "Ivanova", "Mensah", "Rossi", "Tanaka", "Walsh", "Young"};
        static final String[] TITLES = {"Dune", "Emma", "Middlemarch", "Beloved", "Ulysses", "Kindred",
            "The Hobbit", "Persuasion", "Solaris", "Frankenstein", "Dracula", "Hamlet", "Moby-Dick",
            "War, and Peace", "Pride and Prejudice", "Things Fall Apart", "Clean Code", "Refactoring",
            "Working Effectively, with Legacy Code", "Hyperion", "Neuromancer", "Rebecca", "Jane Eyre"};
        static final String[] PLANS = {"STANDARD", "STANDARD", "STANDARD", "STUDENT", "STUDENT", "SENIOR",
            "FAMILY"};

        /** Fuzz input N: size picked from the seed. */
        static String fuzz(long seed) {
            Random r = new Random(seed * 7919L + 17);
            return generate(seed, 6 + r.nextInt(30), 80 + r.nextInt(320));
        }

        static final class L {
            String item;
            String member;
            LocalDate due;
            L(String item, String member, LocalDate due) {
                this.item = item;
                this.member = member;
                this.due = due;
            }
        }

        static String generate(long seed, int targetMembers, int events) {
            Random r = new Random(seed);
            LocalDate start = LocalDate.of(2024, 1, 1).plusDays(r.nextInt(400));
            // the span grows with the number of events, so bills and suspensions happen
            int span = Math.max(40, Math.min(400, events / 2 + r.nextInt(120)));

            List<String> ids = new ArrayList<>();
            List<String> plans = new ArrayList<>();
            List<L> open = new ArrayList<>();
            int nextItem = 1;
            StringBuilder sb = new StringBuilder();

            LocalDate d = start;
            LocalDate lastBillCheck = start;
            int written = 0;
            while (written < events) {
                // advance the clock now and then; the last stretch is at most `span` days long
                double step = (double) span / Math.max(1, events);
                if (r.nextDouble() < step) {
                    d = d.plusDays(1 + (step > 1 ? r.nextInt((int) Math.ceil(step)) : 0));
                }
                // month-end billing when we cross into a new month
                if (d.getMonthValue() != lastBillCheck.getMonthValue() || d.getYear() != lastBillCheck.getYear()) {
                    LocalDate monthEnd = lastBillCheck.withDayOfMonth(lastBillCheck.lengthOfMonth());
                    if (r.nextInt(10) < 9) {
                        sb.append(monthEnd).append(",BILL\n");
                        written++;
                        if (r.nextInt(15) == 0) {
                            sb.append(monthEnd).append(",BILL\n"); // already billed
                            written++;
                        }
                    }
                    lastBillCheck = d;
                }
                String line;
                int k = r.nextInt(1000);
                boolean needMembers = ids.size() < Math.min(targetMembers, 3 + written / 4);
                if (ids.isEmpty() || (needMembers && k < 300) || (ids.size() < targetMembers && k < 40)) {
                    String id;
                    String plan = PLANS[r.nextInt(PLANS.length)];
                    if (r.nextInt(40) == 0 && !ids.isEmpty()) {
                        id = ids.get(r.nextInt(ids.size())); // duplicate join
                    } else {
                        id = String.format(Locale.ROOT, "M%04d", ids.size() + 1);
                        ids.add(id);
                        plans.add(plan);
                    }
                    if (r.nextInt(5) == 0) plan = plan.toLowerCase(Locale.ROOT);
                    if (r.nextInt(60) == 0) plan = "GOLD";
                    line = d + ",JOIN," + id + "," + name(r) + "," + plan;
                } else if (k < 330) {
                    // return something due exactly today, or one day ago: the boundary cases
                    L hit = null;
                    for (L l : open) {
                        if (l.due.equals(d) || l.due.plusDays(1).equals(d)) {
                            hit = l;
                            break;
                        }
                    }
                    if (hit == null) {
                        continue;
                    }
                    open.remove(hit);
                    line = d + ",RETURN," + hit.member + "," + hit.item;
                } else if (k < 560) {
                    String m = ids.get(r.nextInt(ids.size()));
                    String item;
                    if (r.nextInt(25) == 0 && !open.isEmpty()) {
                        item = open.get(r.nextInt(open.size())).item; // already on loan
                    } else {
                        item = String.format(Locale.ROOT, "B%05d", nextItem++);
                    }
                    String title = TITLES[r.nextInt(TITLES.length)];
                    if (title.contains(",")) title = "\"" + title + "\"";
                    line = d + "," + cmd(r, "BORROW") + "," + m + "," + item + (r.nextInt(30) == 0 ? "" : "," + title);
                    String p = plans.get(ids.indexOf(m));
                    int days = p.equals("STUDENT") ? 14 : p.equals("SENIOR") ? 28 : 21;
                    open.add(new L(item, m, d.plusDays(days)));
                } else if (k < 720) {
                    if (open.isEmpty()) continue;
                    L l = open.get(r.nextInt(Math.min(open.size(), 1 + open.size() / 2)));
                    String who = r.nextInt(30) == 0 ? ids.get(r.nextInt(ids.size())) : l.member;
                    open.remove(l);
                    line = d + "," + cmd(r, "RETURN") + "," + who + "," + l.item;
                } else if (k < 790) {
                    if (open.isEmpty()) continue;
                    L l = open.get(r.nextInt(open.size()));
                    line = d + "," + cmd(r, "RENEW") + "," + l.member + "," + l.item;
                    String p = plans.get(ids.indexOf(l.member));
                    int days = p.equals("STUDENT") ? 14 : p.equals("SENIOR") ? 28 : 21;
                    if (!d.isAfter(l.due)) l.due = d.plusDays(days);
                } else if (k < 890) {
                    String m = ids.get(r.nextInt(ids.size()));
                    line = d + "," + cmd(r, "PAY") + "," + m + "," + amount(r);
                } else if (k < 900) {
                    if (open.isEmpty()) continue;
                    L l = open.remove(r.nextInt(open.size()));
                    line = d + ",LOST," + l.member + "," + l.item;
                } else if (k < 915) {
                    line = d + ",WAIVE," + ids.get(r.nextInt(ids.size())) + "," + amount(r);
                } else if (k < 930) {
                    int i = r.nextInt(ids.size());
                    String np = PLANS[r.nextInt(PLANS.length)];
                    plans.set(i, np);
                    line = d + ",UPGRADE," + ids.get(i) + "," + (r.nextInt(4) == 0 ? np.toLowerCase(Locale.ROOT) : np);
                } else if (k < 940) {
                    line = d + ",LEAVE," + ids.get(r.nextInt(ids.size()));
                } else if (k < 950) {
                    line = d + ",STATEMENT," + ids.get(r.nextInt(ids.size()));
                } else if (k < 975) {
                    String[] kinds = {"OVERDUE", "OVERDUE", "BALANCES", "ACTIVITY", "PLANS", "overdue"};
                    line = d + ",REPORT," + kinds[r.nextInt(kinds.length)];
                } else {
                    line = noise(r, d, ids);
                }
                sb.append(line).append('\n');
                written++;
                if (r.nextInt(50) == 0) {
                    sb.append(r.nextBoolean() ? "\n" : "# note from the night shift\n");
                }
            }
            LocalDate today = d.plusDays(r.nextInt(20));
            StringBuilder out = new StringBuilder();
            out.append("# --today ").append(today).append('\n');
            out.append("# generated by GenEvents seed ").append(seed).append('\n');
            for (String line : sb.toString().split("\n", -1)) {
                if (line.startsWith("\u0000FUTURE")) {
                    int comma = line.indexOf(',');
                    line = today.plusDays(Integer.parseInt(line.substring(7, comma))) + line.substring(comma);
                }
                out.append(line).append('\n');
            }
            out.setLength(out.length() - 1); // split kept the final empty string
            return out.toString();
        }

        static String cmd(Random r, String c) {
            int k = r.nextInt(40);
            if (k == 0) return c.toLowerCase(Locale.ROOT);
            if (k == 1) return " " + c;
            return c;
        }

        static String name(Random r) {
            String f = FIRST[r.nextInt(FIRST.length)];
            String l = LAST[r.nextInt(LAST.length)];
            int k = r.nextInt(12);
            if (k == 0) return "\"" + l + ", " + f + "\"";
            if (k == 1) return "\"" + f + " \"\"" + f.charAt(0) + "\"\" " + l + "\"";
            return f + " " + l;
        }

        static String amount(Random r) {
            int k = r.nextInt(10);
            int cents = 1 + r.nextInt(4000);
            if (k == 0) return Integer.toString(cents / 100 + 1);
            if (k == 1) return (cents / 100) + "." + (cents % 10);
            if (k == 2) {
                String[] tricky = {"4.35", "0.29", "1.15", "2.30", "9.95", "0.57", "16.10", "8.20", "0.07"};
                return tricky[r.nextInt(tricky.length)];
            }
            if (k == 3 && r.nextInt(4) == 0) {
                String[] bad = {"-5.00", "abc", "1.234", "0", "0.00", "$3", "1,50"};
                return bad[r.nextInt(bad.length)];
            }
            return (cents / 100) + "." + String.format(Locale.ROOT, "%02d", cents % 100);
        }

        static String noise(Random r, LocalDate d, List<String> ids) {
            switch (r.nextInt(8)) {
                case 0: return d.toString().replace('-', '/') + ",BORROW,M0001,B99999,Emma";
                case 1: return d + ",RESERVE," + ids.get(0) + ",B00001";
                case 2: return d + ",BORROW," + ids.get(0);
                case 3: return "\u0000FUTURE" + (1 + r.nextInt(30)) + ",PAY," + ids.get(0) + ",1.00";
                case 4: return d + ",RETURN,M9999,B00001";
                case 5: return d + ",REPORT,FINES";
                case 6: return "2024-02-30,JOIN,M9998,Nobody,STANDARD";
                default: return d.toString();
            }
        }
    }
// GEN-END
}
