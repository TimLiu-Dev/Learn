// The final: a fuzzing harness and a model checker in one kit.
//  1. Fuzz Calc's optimising pipeline until the seeded crash turns up, minimise it, keep it as a regression test.
//  2. Model-check a lease-based lock, without and with fencing tokens (L57), and print the shortest counterexample.
import java.util.*;
import java.util.function.*;

public class Kit {
    // ---------- 1. Fuzzing ----------
    static String target(String src) {
        try { return Fold.compiled(src); } catch (Throwable e) { return "CRASH " + e.getClass().getSimpleName(); }
    }

    static String kind(String outcome) {
        if (outcome.startsWith("CRASH")) return outcome;
        if (outcome.startsWith("CalcError")) return outcome.split(" at ")[0].replaceAll("'[^']*'", "'?'");
        return "value";
    }

    static String mutate(String s, Random rnd) {
        StringBuilder b = new StringBuilder(s);
        String alphabet = "0123456789 +-*/%^()";
        switch (rnd.nextInt(4)) {
            case 0 -> { if (b.length() > 0) { int i = rnd.nextInt(b.length()); b.setCharAt(i, alphabet.charAt(rnd.nextInt(alphabet.length()))); } }
            case 1 -> { int p = rnd.nextInt(b.length() + 1); b.insert(p, alphabet.charAt(rnd.nextInt(alphabet.length()))); }
            case 2 -> { if (b.length() > 0) b.deleteCharAt(rnd.nextInt(b.length())); }
            default -> { if (b.length() > 0) { int i = rnd.nextInt(b.length()); int p = rnd.nextInt(b.length() + 1); b.insert(p, b.substring(i, Math.min(b.length(), i + 4))); } }
        }
        return b.toString();
    }

    record Found(String input, int at) {}

    static Found fuzzUntilCrash(List<String> seeds, long seed, int budget) {
        Random rnd = new Random(seed); List<String> corpus = new ArrayList<>(seeds); Set<String> seen = new HashSet<>();
        for (String s : seeds) seen.add(kind(target(s)));
        for (int i = 1; i <= budget; i++) {
            String input = mutate(corpus.get(rnd.nextInt(corpus.size())), rnd);
            String k = kind(target(input));
            if (k.startsWith("CRASH")) return new Found(input, i);
            if (seen.add(k)) corpus.add(input);                  // a new kind of result: keep the input
        }
        return null;
    }

    static String ddmin(String input, Predicate<String> fails) {
        String s = input; int n = 2;
        while (s.length() >= 2) {
            int chunk = (s.length() + n - 1) / n;
            String smaller = null;
            for (int start = 0; start < s.length() && smaller == null; start += chunk) {
                String candidate = s.substring(0, start) + s.substring(Math.min(s.length(), start + chunk));
                if (fails.test(candidate)) smaller = candidate;
            }
            if (smaller != null) { s = smaller; n = Math.max(n - 1, 2); }
            else if (chunk == 1) break;
            else n = Math.min(n * 2, s.length());
        }
        return s;
    }

    // ---------- 2. Model checking ----------
    record Move<S>(String action, S state) {}
    record Checked<S>(int states, List<Move<S>> trace) {}

    static <S> Checked<S> shortestViolation(S init, Function<S, List<Move<S>>> next, Predicate<S> ok) {
        Map<S, Move<S>> parent = new HashMap<>(); ArrayDeque<S> queue = new ArrayDeque<>(List.of(init)); parent.put(init, null);
        while (!queue.isEmpty()) {
            S s = queue.removeFirst();
            if (!ok.test(s)) {
                List<Move<S>> trace = new ArrayList<>(); S cur = s;
                for (Move<S> how = parent.get(cur); how != null; how = parent.get(cur)) { trace.add(new Move<>(how.action(), cur)); cur = how.state(); }
                trace.add(new Move<>("start", init));
                Collections.reverse(trace);
                return new Checked<>(parent.size(), trace);
            }
            for (Move<S> m : next.apply(s)) if (!parent.containsKey(m.state())) { parent.put(m.state(), new Move<>(m.action(), s)); queue.add(m.state()); }
        }
        return new Checked<>(parent.size(), null);
    }

    // A lock server grants leases with increasing tokens; a lease can expire at any moment (the holder
    // may be paused in GC and not know). Storage remembers the largest token it accepted.
    record Lease(int holder, int issued, List<String> pc, List<Integer> token, int storageMax, boolean stale) {
        @Override public String toString() {
            return "holder=" + (holder < 0 ? "none" : "c" + holder) + " pc=" + pc + " tokens=" + token + " storage max=" + storageMax;
        }
    }

    static final int MAX_TOKENS = 3;                             // bound the model: at most 3 leases ever

    static <T> List<T> with(List<T> list, int i, T value) { List<T> copy = new ArrayList<>(list); copy.set(i, value); return List.copyOf(copy); }

    static List<Move<Lease>> leaseNext(Lease s, boolean fencing) {
        List<Move<Lease>> out = new ArrayList<>();
        if (s.holder() >= 0) out.add(new Move<>("lease of c" + s.holder() + " expires", new Lease(-1, s.issued(), s.pc(), s.token(), s.storageMax(), s.stale())));
        for (int c = 0; c <= 1; c++) {
            switch (s.pc().get(c)) {
                case "idle" -> {
                    if (s.holder() < 0 && s.issued() < MAX_TOKENS)
                        out.add(new Move<>("c" + c + " acquires, token " + (s.issued() + 1),
                                new Lease(c, s.issued() + 1, with(s.pc(), c, "holding"), with(s.token(), c, s.issued() + 1), s.storageMax(), s.stale())));
                }
                case "holding" -> {
                    int t = s.token().get(c);
                    if (fencing && t < s.storageMax())
                        out.add(new Move<>("c" + c + " writes with token " + t + ": rejected", new Lease(s.holder(), s.issued(), with(s.pc(), c, "idle"), s.token(), s.storageMax(), s.stale())));
                    else
                        out.add(new Move<>("c" + c + " writes with token " + t,
                                new Lease(s.holder(), s.issued(), with(s.pc(), c, "wrote"), s.token(), Math.max(s.storageMax(), t), s.stale() || t < s.storageMax())));
                }
                case "wrote" -> out.add(new Move<>("c" + c + " releases",
                        new Lease(s.holder() == c ? -1 : s.holder(), s.issued(), with(s.pc(), c, "idle"), s.token(), s.storageMax(), s.stale())));
                default -> throw new IllegalStateException(s.pc().get(c));
            }
        }
        return out;
    }

    public static void main(String[] args) {
        List<String> seeds = List.of("1 + 2 * 3", "2 ^ 3 ^ 2", "(7 % 4) / 2", "-2 ^ 2", "8 - 3 - 2");
        Found f = fuzzUntilCrash(seeds, 14, 100_000);
        if (f == null) throw new IllegalStateException("no crash found");
        System.out.println("fuzzing found " + target(f.input()) + " after " + f.at() + " inputs: \"" + f.input() + "\"");
        String small = ddmin(f.input(), s -> target(s).startsWith("CRASH"));
        System.out.println("minimised: \"" + small + "\"");
        for (boolean bug : new boolean[] { true, false }) {
            Fold.pow2Table = bug;
            System.out.println("regression \"" + small + "\" with the seeded bug " + (bug ? "in" : "fixed") + ": " + target(small) + " (interpreter says " + Fold.interpreted(small) + ")");
        }

        Lease init = new Lease(-1, 0, List.of("idle", "idle"), List.of(0, 0), 0, false);
        for (boolean fencing : new boolean[] { false, true }) {
            Checked<Lease> r = shortestViolation(init, s -> leaseNext(s, fencing), s -> !s.stale());
            String name = fencing ? "lease lock with fencing" : "lease lock without fencing";
            if (r.trace() == null) { System.out.println(name + ": " + r.states() + " states, no stale write is ever accepted"); continue; }
            System.out.println(name + ": a stale write is accepted; shortest counterexample, " + (r.trace().size() - 1) + " steps:");
            for (int i = 0; i < r.trace().size(); i++) System.out.printf("  %d. %-30s %s%n", i, r.trace().get(i).action(), r.trace().get(i).state());
        }
    }
}
