import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

public class Practice {
    sealed interface Res<E, A> permits Ok, Err {}
    record Ok<E, A>(A value) implements Res<E, A> {}
    record Err<E, A>(E error) implements Res<E, A> {}

    static <E, A, B> Res<E, B> flatMap(Res<E, A> r, Function<A, Res<E, B>> f) {
        if (r instanceof Ok<E, A> ok) return f.apply(ok.value());          // the next step may fail too
        return new Err<>(((Err<E, A>) r).error());                         // skip every later step
    }

    // Independent checks: keep the errors of BOTH sides.
    static <A, B, R> Res<List<String>, R> both(Res<String, A> ra, Res<String, B> rb, BiFunction<A, B, R> f) {
        if (ra instanceof Ok<String, A> a && rb instanceof Ok<String, B> b) return new Ok<>(f.apply(a.value(), b.value()));
        List<String> errors = new ArrayList<>();
        if (ra instanceof Err<String, A> e) errors.add(e.error());
        if (rb instanceof Err<String, B> e) errors.add(e.error());
        return new Err<>(errors);
    }

    // CHECKS
    static Res<String, Integer> age(String s) {
        try { return new Ok<>(Integer.parseInt(s)); } catch (NumberFormatException e) { return new Err<>("age '" + s + "' is not a number"); }
    }
    static Res<String, Integer> adult(int n) { return n >= 18 ? new Ok<>(n) : new Err<>("age " + n + " is under 18"); }

    public static void main(String[] args) {
        check("flatMap chains steps that succeed", new Ok<>(30), () -> flatMap(age("30"), Practice::adult));
        check("flatMap passes on the step's own error", new Err<>("age 12 is under 18"), () -> flatMap(age("12"), Practice::adult));
        check("flatMap stops at the first error", "Err[error=age 'abc' is not a number] ran=false", () -> {
            boolean[] ran = {false};
            Res<String, Integer> r = flatMap(age("abc"), n -> { ran[0] = true; return adult(n); });
            return r + " ran=" + ran[0];
        });
        check("both combines two successes", new Ok<>("Ada is 36"), () -> both(new Ok<>("Ada"), age("36"), (n, a) -> n + " is " + a));
        check("both reports every error", new Err<>(List.of("name is blank", "age 'x' is not a number")),
              () -> both(new Err<String, String>("name is blank"), age("x"), (n, a) -> n + " " + a));
        check("both reports a single error too", new Err<>(List.of("age 'x' is not a number")),
              () -> both(new Ok<>("Ada"), age("x"), (n, a) -> n + " " + a));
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
