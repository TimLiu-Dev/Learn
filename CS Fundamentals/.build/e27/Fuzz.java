// Three fuzzers against L54's Calc (parse, then interpret): random text, blind mutation of seeds,
// and mutation guided by feedback. Then the crash it finds is minimised by delta debugging.
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.regex.*;

public class Fuzz {
    // Run every input on one worker thread with a small stack, so deep recursion fails on small inputs.
    static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(null, r, "target", 256 * 1024L); t.setDaemon(true); return t;
    });

    record Outcome(String kind, int reached) {}     // reached: how much of the input the parser got through

    // The fuzz target. A CalcError is Calc rejecting bad input politely; anything else is a crash.
    static Outcome runTarget(String src) {
        try {
            return worker.submit(() -> {
                try { Interp.interpret(Parser.parse(src)); return new Outcome("ok", src.length()); }
                catch (CalcError e) {
                    String msg = e.getMessage();
                    String kind = "error: " + msg.split(" at ")[0].replaceAll("'[^']*'", "'?'");
                    boolean lexical = msg.startsWith("unexpected character") || msg.startsWith("number too large");
                    boolean parseError = msg.startsWith("expected");
                    int reached = lexical ? 0 : parseError ? offsetOf(src, msg.substring(msg.indexOf(" at ") + 4).split(" ")[0]) : src.length();
                    return new Outcome(kind, reached);
                }
                catch (Throwable e) { return new Outcome("CRASH " + e.getClass().getSimpleName(), src.length()); }
            }).get();
        } catch (InterruptedException | ExecutionException e) { throw new IllegalStateException(e); }
    }

    static int offsetOf(String src, String lineCol) {               // "2:7" -> index into src
        String[] lc = lineCol.split(":");
        int i = 0;
        for (int l = 1; l < Integer.parseInt(lc[0]); l++) i = src.indexOf('\n', i) + 1;
        return Math.min(src.length(), i + Integer.parseInt(lc[1]) - 1);
    }

    // Feedback we can see from outside the parser: the kind of result, and how deeply nested the
    // part it got through was, in power-of-two buckets (like AFL's hit-count buckets). Real fuzzers
    // get this from instrumentation instead. A new feature makes an input "interesting".
    static Set<String> features(String src, Outcome o) {
        int depth = 0, max = 0, run = 0;
        for (char c : src.substring(0, o.reached()).toCharArray()) {
            if (c == '(') depth++; else if (c == ')') depth--;
            run = c == '-' ? run + 1 : 0;
            max = Math.max(max, Math.max(depth, run));
        }
        return Set.of(o.kind(), o.kind() + " at depth bucket " + (32 - Integer.numberOfLeadingZeros(max)));
    }

    static final String ALPHABET = "0123456789 xy+-*/%^()=;let";
    static final int MAX_LEN = 4000;

    static String mutate(String s, List<String> corpus, Random rnd) {
        StringBuilder b = new StringBuilder(s);
        switch (rnd.nextInt(5)) {
            case 0 -> { if (b.length() > 0) { int i = rnd.nextInt(b.length()); b.setCharAt(i, ch(rnd)); } }     // replace
            case 1 -> { int p = rnd.nextInt(b.length() + 1); b.insert(p, ch(rnd)); }                          // insert
            case 2 -> { if (b.length() > 0) b.deleteCharAt(rnd.nextInt(b.length())); }                         // delete
            case 3 -> { if (b.length() > 0) {                                                                // duplicate a slice
                int from = rnd.nextInt(b.length()), to = Math.min(b.length(), from + 1 + rnd.nextInt(b.length() - from));
                int p = rnd.nextInt(b.length() + 1);
                b.insert(p, b.substring(from, to)); } }
            default -> { String o = corpus.get(rnd.nextInt(corpus.size()));                                  // splice two inputs
                b.setLength(rnd.nextInt(b.length() + 1)); int from = rnd.nextInt(o.length() + 1); b.append(o, from, o.length()); }
        }
        return b.length() > MAX_LEN ? b.substring(0, MAX_LEN) : b.toString();
    }

    static char ch(Random rnd) { return ALPHABET.charAt(rnd.nextInt(ALPHABET.length())); }

    // Like AFL's havoc stage: stack 1, 2, 4 or 8 random mutations on one input.
    static String havoc(String s, List<String> corpus, Random rnd) {
        int n = 1 << rnd.nextInt(4);
        for (int i = 0; i < n; i++) s = mutate(s, corpus, rnd);
        return s;
    }

    static class Report {
        final String name; int runs = 0, ok = 0, crashAt = 0; final Set<String> outcomes = new HashSet<>(); String crash, crashKind;
        Report(String name) { this.name = name; }
        void add(String input, String outcome) {
            runs++; if (outcome.equals("ok")) ok++; outcomes.add(outcome);
            if (outcome.startsWith("CRASH") && crash == null) { crash = input; crashKind = outcome; crashAt = runs; }
        }
        @Override public String toString() {
            return String.format("%-18s ran ok %5d   kinds of result %2d   %s", name, ok, outcomes.size(),
                    crash == null ? "no crash" : crashKind + " at input " + crashAt + " (" + crash.length() + " chars)");
        }
    }

    static final List<String> SEEDS = List.of("let x = 3; x * (x + 1)", "1 + 2 * 3", "8 - 3 - 2", "2 ^ 3 ^ 2", "-2 ^ 2", "(7 % 4) / 2");

    static Report fuzz(String name, int budget, long seed, BiFunction<Random, List<String>, String> next, boolean guided) {
        Random rnd = new Random(seed); List<String> corpus = new ArrayList<>(SEEDS); Set<String> seen = new HashSet<>(); Report r = new Report(name);
        for (String s : SEEDS) seen.addAll(features(s, runTarget(s)));
        for (int i = 0; i < budget; i++) {
            String input = next.apply(rnd, corpus);
            Outcome outcome = runTarget(input);
            r.add(input, outcome.kind());
            if (r.crash != null) return r;
            if (guided && seen.addAll(features(input, outcome))) corpus.add(input);    // keep what found something new
        }
        return r;
    }

    // Delta debugging (Zeller & Hildebrandt): remove chunks, halving the chunk size, while the input still fails.
    static int tests = 0;
    static String ddmin(String input, Predicate<String> fails) {
        String s = input; int n = 2;
        while (s.length() >= 2) {
            int chunk = (s.length() + n - 1) / n;
            boolean reduced = false;
            for (int start = 0; start < s.length(); start += chunk) {
                String candidate = s.substring(0, start) + s.substring(Math.min(s.length(), start + chunk));
                tests++;
                if (fails.test(candidate)) { s = candidate; n = Math.max(n - 1, 2); reduced = true; break; }
            }
            if (!reduced) { if (chunk == 1) break; n = Math.min(n * 2, s.length()); }
        }
        return s;
    }

    // "aaab" -> "'a' x3 'b'": run-length, for printing long inputs
    static String runs(String s) {
        StringJoiner j = new StringJoiner(" ");
        Matcher m = Pattern.compile("(.)\\1*").matcher(s);
        while (m.find()) j.add("'" + m.group().charAt(0) + "'" + (m.group().length() > 1 ? " x" + m.group().length() : ""));
        return j.toString();
    }

    public static void main(String[] args) {
        int budget = 20_000;
        System.out.println(fuzz("random text", budget, 1, (rnd, c) -> {
            char[] cs = new char[1 + rnd.nextInt(20)];
            for (int i = 0; i < cs.length; i++) cs[i] = (char) (32 + rnd.nextInt(95));
            return new String(cs);
        }, false));
        System.out.println(fuzz("blind mutation", budget, 1, (rnd, c) -> havoc(c.get(rnd.nextInt(c.size())), c, rnd), false));
        Report g = fuzz("guided mutation", budget, 1, (rnd, c) -> havoc(c.get(rnd.nextInt(c.size())), c, rnd), true);
        System.out.println(g);

        if (g.crash == null) return;
        String small = ddmin(g.crash, s -> runTarget(s).kind().startsWith("CRASH"));
        System.out.println("minimised in " + tests + " runs: " + g.crash.length() + " -> " + small.length() + " chars: " + runs(small));
        // The regression tests to keep: deep nesting must be rejected politely, never crash.
        for (String deep : List.of("-".repeat(100_000) + "1", "(".repeat(100_000) + "1" + ")".repeat(100_000)))
            System.out.println("regression " + runs(deep.substring(0, 3)) + "... (" + deep.length() + " chars): " + runTarget(deep).kind());
        worker.shutdown();
    }
}
