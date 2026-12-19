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

fun typeOf(t: Term, env: Map<String, Type> = emptyMap()): Type =
    TODO("one branch per rule: Lit, BoolLit, Var, Lam, App, Add, If")
