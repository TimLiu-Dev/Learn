sealed interface Res<out E, out A>
data class Ok<out A>(val value: A) : Res<Nothing, A>
data class Err<out E>(val error: E) : Res<E, Nothing>

fun <E, A, B> Res<E, A>.map(f: (A) -> B): Res<E, B> = when (this) {
    is Ok -> Ok(f(value))
    is Err -> this
}

fun <E, A, B> Res<E, A>.flatMap(f: (A) -> Res<E, B>): Res<E, B> =
    when (this) {
        is Ok -> f(value)                   // the next step may fail too
        is Err -> this                      // skip every later step
    }

// Independent checks: keep the errors of BOTH sides.
fun <A, B, R> both(ra: Res<String, A>, rb: Res<String, B>, f: (A, B) -> R): Res<List<String>, R> =
    when {
        ra is Ok && rb is Ok -> Ok(f(ra.value, rb.value))
        ra is Err -> Err(listOf(ra.error))  // stops at the first error, like flatMap
        else -> Err(listOf((rb as Err).error))
    }
