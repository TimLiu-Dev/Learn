import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// A result type with a typed error, and two ways to combine results.
public class Results {
    sealed interface Res<E, A> permits Ok, Err {
        default <B> Res<E, B> map(Function<A, B> f) {
            return switch (this) {
                case Ok<E, A> ok -> new Ok<>(f.apply(ok.value()));
                case Err<E, A> err -> new Err<>(err.error());
            };
        }
        default <B> Res<E, B> flatMap(Function<A, Res<E, B>> f) {
            return switch (this) {
                case Ok<E, A> ok -> f.apply(ok.value());              // the next step may fail too
                case Err<E, A> err -> new Err<>(err.error());         // an error skips every later step
            };
        }
    }
    record Ok<E, A>(A value) implements Res<E, A> {}
    record Err<E, A>(E error) implements Res<E, A> {}

    static Res<String, String> parseName(String s) { return s.isBlank() ? new Err<>("name is blank") : new Ok<>(s.trim()); }
    static Res<String, Integer> parseAge(String s) {
        int n;
        try { n = Integer.parseInt(s); } catch (NumberFormatException e) { return new Err<>("age '" + s + "' is not a number"); }
        return n >= 0 && n <= 150 ? new Ok<>(n) : new Err<>("age " + n + " is out of range");
    }
    static Res<String, String> parseEmail(String s) { return s.contains("@") ? new Ok<>(s) : new Err<>("email '" + s + "' has no @"); }

    record Signup(String name, int age, String email) {}

    // Fail fast: flatMap stops at the first error.
    static Res<String, Signup> signupFailFast(String name, String age, String email) {
        return parseName(name).flatMap(n -> parseAge(age).flatMap(a -> parseEmail(email).map(e -> new Signup(n, a, e))));
    }

    interface Fn3<A, B, C, R> { R apply(A a, B b, C c); }

    // Accumulate: run every check, then keep all the errors.
    static <A, B, C, R> Res<List<String>, R> combine(Res<String, A> ra, Res<String, B> rb, Res<String, C> rc, Fn3<A, B, C, R> f) {
        List<String> errors = List.of(ra, rb, rc).stream()
            .filter(r -> r instanceof Err).map(r -> (String) ((Err<?, ?>) r).error()).toList();
        if (!errors.isEmpty()) return new Err<>(errors);
        return new Ok<>(f.apply(((Ok<String, A>) ra).value(), ((Ok<String, B>) rb).value(), ((Ok<String, C>) rc).value()));
    }
    static Res<List<String>, Signup> signupAllErrors(String name, String age, String email) {
        return combine(parseName(name), parseAge(age), parseEmail(email), Signup::new);
    }

    public static void main(String[] args) {
        System.out.println(signupFailFast("Ada", "36", "ada@example.com"));
        System.out.println(signupFailFast(" ", "abc", "nowhere"));
        System.out.println(signupAllErrors(" ", "abc", "nowhere"));

        // Java's nearest built-in, Optional, has map and flatMap but no room for a reason.
        Optional<Integer> o = Optional.of("abc").flatMap(s -> parseAge(s) instanceof Ok<String, Integer> ok ? Optional.of(ok.value()) : Optional.empty());
        System.out.println(o);
    }
}
