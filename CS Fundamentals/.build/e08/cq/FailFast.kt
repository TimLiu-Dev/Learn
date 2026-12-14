sealed interface Res<out E, out A>
data class Ok<out A>(val value: A) : Res<Nothing, A>
data class Err<out E>(val error: E) : Res<E, Nothing>

inline fun <E, A, B> Res<E, A>.flatMap(f: (A) -> Res<E, B>): Res<E, B> = when (this) {
    is Ok -> f(value)
    is Err -> this
}

val log = mutableListOf<String>()
fun step(name: String, ok: Boolean): Res<String, Int> {
    log += name
    return if (ok) Ok(1) else Err(name)
}

fun main() {
    val r = step("a", true).flatMap { step("b", false) }.flatMap { step("c", true) }
    println("$log $r")
}
