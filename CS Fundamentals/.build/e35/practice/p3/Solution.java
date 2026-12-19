import java.util.*;

public class Practice {
    sealed interface Ty permits TVar, TCon, TFun {}
    record TVar(int id) implements Ty {}
    record TCon(String name) implements Ty {}
    record TFun(Ty from, Ty to) implements Ty {}
    static final Ty INT = new TCon("int"), BOOL = new TCon("bool");

    static class TypeError extends RuntimeException { TypeError(String m) { super(m); } }

    static class Unifier {
        final Map<Integer, Ty> subst = new HashMap<>();

        Ty resolve(Ty t) {
            return switch (t) {
                case TVar v -> subst.containsKey(v.id()) ? resolve(subst.get(v.id())) : v;
                case TFun f -> new TFun(resolve(f.from()), resolve(f.to()));
                case TCon c -> c;
            };
        }

        boolean occurs(int id, Ty t) {
            return switch (resolve(t)) {
                case TVar v -> v.id() == id;
                case TFun f -> occurs(id, f.from()) || occurs(id, f.to());
                case TCon c -> false;
            };
        }

        void unify(Ty a, Ty b) {
            Ty x = resolve(a), y = resolve(b);
            if (x.equals(y)) return;
            if (x instanceof TVar v) bind(v, y);
            else if (y instanceof TVar v) bind(v, x);
            else if (x instanceof TFun f && y instanceof TFun g) { unify(f.from(), g.from()); unify(f.to(), g.to()); }
            else throw new TypeError("cannot unify " + x + " with " + y);
        }

        private void bind(TVar v, Ty t) {
            if (occurs(v.id(), t)) throw new TypeError("infinite type: t" + v.id() + " = " + t);
            subst.put(v.id(), t);
        }
    }

    static String attempt(Unifier u, Ty a, Ty b) {
        try { u.unify(a, b); return "ok"; } catch (TypeError e) { return "TypeError"; }
    }

    // CHECKS
    public static void main(String[] args) {
        TVar t0 = new TVar(0), t1 = new TVar(1), t2 = new TVar(2);
        check("a variable unifies with a constant", INT, () -> { var u = new Unifier(); u.unify(t0, INT); return u.resolve(t0); });
        check("function types unify part by part, in either order", new TFun(BOOL, INT), () -> {
            var u = new Unifier(); u.unify(new TFun(t0, INT), new TFun(BOOL, t1)); return u.resolve(new TFun(t0, t1));
        });
        check("solutions chain through other variables", new TFun(INT, INT), () -> {
            var u = new Unifier(); u.unify(t0, t1); u.unify(t1, new TFun(t2, t2)); u.unify(t2, INT); return u.resolve(t0);
        });
        check("different constants, or a constant and a function, do not unify", List.of("TypeError", "TypeError", "TypeError"), () -> {
            var u = new Unifier(); u.unify(t0, INT);
            return List.of(attempt(new Unifier(), INT, BOOL), attempt(new Unifier(), INT, new TFun(t0, t0)), attempt(u, t0, BOOL));
        });
        check("the occurs check rejects an infinite type", List.of("TypeError", "TypeError"), () -> {
            var u = new Unifier(); u.unify(t1, new TFun(t0, INT));
            return List.of(attempt(new Unifier(), t0, new TFun(t0, t1)), attempt(u, t0, t1));
        });
        check("a variable unified with itself is fine", new TFun(t0, t0), () -> {
            var u = new Unifier(); u.unify(new TFun(t0, t0), new TFun(t0, t0)); return u.resolve(new TFun(t0, t0));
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
