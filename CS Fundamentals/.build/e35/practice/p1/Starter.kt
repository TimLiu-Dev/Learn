sealed interface Term
data class V(val name: String) : Term
data class Lam(val param: String, val body: Term) : Term
data class App(val fn: Term, val arg: Term) : Term

fun freeVars(t: Term): Set<String> = when (t) {
    is V -> setOf(t.name)
    is Lam -> freeVars(t.body) - t.param
    is App -> freeVars(t.fn) + freeVars(t.arg)
}

// t[x := s]
fun subst(t: Term, x: String, s: Term): Term =
    TODO("three cases; for Lam: shadowed, safe, or rename the parameter first")
