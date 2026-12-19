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
fun subst(t: Term, x: String, s: Term): Term = when (t) {
    is V -> if (t.name == x) s else t
    is App -> App(subst(t.fn, x, s), subst(t.arg, x, s))
    is Lam -> when {
        t.param == x -> t                                    // shadowed: x is not free inside
        t.param !in freeVars(s) -> Lam(t.param, subst(t.body, x, s))
        else -> {                                            // would capture: rename the binder first
            var fresh = t.param + "'"
            while (fresh in freeVars(s) || fresh in freeVars(t.body)) fresh += "'"
            Lam(fresh, subst(subst(t.body, t.param, V(fresh)), x, s))
        }
    }
}
