sealed interface Type
object TInt : Type { override fun toString() = "Int" }
object TBool : Type { override fun toString() = "Bool" }
data class Fn(val from: Type, val to: Type) : Type

sealed interface Term
data class Lit(val n: Int) : Term
data class BoolLit(val b: Boolean) : Term
data class Var(val name: String) : Term
data class Lam(val param: String, val type: Type, val body: Term) : Term
data class App(val fn: Term, val arg: Term) : Term
data class Add(val left: Term, val right: Term) : Term
data class If(val cond: Term, val then: Term, val els: Term) : Term

class TypeError(message: String) : Exception(message)

fun typeOf(t: Term, env: Map<String, Type> = emptyMap()): Type = when (t) {
    is Lit -> TInt
    is BoolLit -> TBool
    is Var -> env[t.name] ?: throw TypeError("unbound variable ${t.name}")
    is Lam -> Fn(t.type, typeOf(t.body, env + (t.param to t.type)))
    is App -> {
        val f = typeOf(t.fn, env)
        val a = typeOf(t.arg, env)
        if (f !is Fn) throw TypeError("not a function: $f")
        if (f.from != a) throw TypeError("argument has type $a, expected ${f.from}")
        f.to
    }
    is Add -> if (typeOf(t.left, env) == TInt && typeOf(t.right, env) == TInt) TInt else throw TypeError("+ needs Int")
    is If -> {
        if (typeOf(t.cond, env) != TBool) throw TypeError("condition must be Bool")
        val a = typeOf(t.then, env)
        val b = typeOf(t.els, env)
        if (a != b) throw TypeError("branches differ: $a vs $b")
        a
    }
}
