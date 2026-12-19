sealed interface Ty
data class TVar(val id: Int) : Ty
data class TCon(val name: String) : Ty
data class TFun(val from: Ty, val to: Ty) : Ty

val INT = TCon("int")
val BOOL = TCon("bool")

class TypeError(message: String) : Exception(message)

class Unifier {
    val subst = HashMap<Int, Ty>()

    fun resolve(t: Ty): Ty = when (t) {
        is TVar -> subst[t.id]?.let { resolve(it) } ?: t
        is TFun -> TFun(resolve(t.from), resolve(t.to))
        is TCon -> t
    }

    fun occurs(id: Int, t: Ty): Boolean = TODO("does TVar(id) appear anywhere in resolve(t)?")

    fun unify(a: Ty, b: Ty): Unit = TODO("resolve both; equal, variable, function, or mismatch")
}
