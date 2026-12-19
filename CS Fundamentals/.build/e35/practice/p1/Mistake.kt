sealed interface Term
data class V(val name: String) : Term
data class Lam(val param: String, val body: Term) : Term
data class App(val fn: Term, val arg: Term) : Term

fun freeVars(t: Term): Set<String> = when (t) {
    is V -> setOf(t.name)
    is Lam -> freeVars(t.body) - t.param
    is App -> freeVars(t.fn) + freeVars(t.arg)
}

// t[x := s], the naive way: no renaming
fun subst(t: Term, x: String, s: Term): Term = when (t) {
    is V -> if (t.name == x) s else t
    is App -> App(subst(t.fn, x, s), subst(t.arg, x, s))
    is Lam -> if (t.param == x) t else Lam(t.param, subst(t.body, x, s))
}
