sealed interface Res<out E, out A>
data class Ok<out A>(val value: A) : Res<Nothing, A>
data class Err<out E>(val error: E) : Res<E, Nothing>

fun <E, A, B> Res<E, A>.map(f: (A) -> B): Res<E, B> = when (this) {
    is Ok -> Ok(f(value))
    is Err -> this
}

fun <E, A, B> Res<E, A>.flatMap(f: (A) -> Res<E, B>): Res<E, B> =
    TODO("Ok: run f on the value; Err: return it without calling f")

// Independent checks: keep the errors of BOTH sides.
fun <A, B, R> both(ra: Res<String, A>, rb: Res<String, B>, f: (A, B) -> R): Res<List<String>, R> =
    TODO("both Ok: Ok(f(a, b)); otherwise Err with every error message, left first")
