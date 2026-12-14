// A result type with a typed error, and two ways to combine results.
sealed interface Res<out E, out A>
data class Ok<out A>(val value: A) : Res<Nothing, A>
data class Err<out E>(val error: E) : Res<E, Nothing>

inline fun <E, A, B> Res<E, A>.map(f: (A) -> B): Res<E, B> = when (this) {
    is Ok -> Ok(f(value))
    is Err -> this
}
inline fun <E, A, B> Res<E, A>.flatMap(f: (A) -> Res<E, B>): Res<E, B> = when (this) {
    is Ok -> f(value)                                     // the next step may fail too
    is Err -> this                                        // an error skips every later step
}

fun parseName(s: String): Res<String, String> = if (s.isBlank()) Err("name is blank") else Ok(s.trim())
fun parseAge(s: String): Res<String, Int> {
    val n = s.toIntOrNull() ?: return Err("age '$s' is not a number")
    return if (n in 0..150) Ok(n) else Err("age $n is out of range")
}
fun parseEmail(s: String): Res<String, String> = if ('@' in s) Ok(s) else Err("email '$s' has no @")

data class Signup(val name: String, val age: Int, val email: String)

// Fail fast: flatMap stops at the first error.
fun signupFailFast(name: String, age: String, email: String): Res<String, Signup> =
    parseName(name).flatMap { n -> parseAge(age).flatMap { a -> parseEmail(email).map { e -> Signup(n, a, e) } } }

// Accumulate: run every check, then keep all the errors.
fun <A, B, C, R> combine(ra: Res<String, A>, rb: Res<String, B>, rc: Res<String, C>, f: (A, B, C) -> R): Res<List<String>, R> {
    val errors = listOf(ra, rb, rc).filterIsInstance<Err<String>>().map { it.error }
    if (errors.isNotEmpty()) return Err(errors)
    return Ok(f((ra as Ok).value, (rb as Ok).value, (rc as Ok).value))
}
fun signupAllErrors(name: String, age: String, email: String): Res<List<String>, Signup> =
    combine(parseName(name), parseAge(age), parseEmail(email), ::Signup)

fun main() {
    println(signupFailFast("Ada", "36", "ada@example.com"))
    println(signupFailFast(" ", "abc", "nowhere"))
    println(signupAllErrors(" ", "abc", "nowhere"))

    // The standard library's Result: the error is always a Throwable, and there's no flatMap.
    val r = runCatching { "42".toInt() }.mapCatching { 100 / (it - 42) }
    println(r)
    println(r.exceptionOrNull()?.javaClass?.simpleName)
}
