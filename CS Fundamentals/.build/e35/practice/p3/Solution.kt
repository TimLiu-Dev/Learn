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

    fun occurs(id: Int, t: Ty): Boolean = when (val r = resolve(t)) {
        is TVar -> r.id == id
        is TFun -> occurs(id, r.from) || occurs(id, r.to)
        is TCon -> false
    }

    fun unify(a: Ty, b: Ty) {
        val x = resolve(a)
        val y = resolve(b)
        when {
            x == y -> {}
            x is TVar -> bind(x, y)
            y is TVar -> bind(y, x)
            x is TFun && y is TFun -> { unify(x.from, y.from); unify(x.to, y.to) }
            else -> throw TypeError("cannot unify $x with $y")
        }
    }

    private fun bind(v: TVar, t: Ty) {
        if (occurs(v.id, t)) throw TypeError("infinite type: t${v.id} = $t")
        subst[v.id] = t
    }
}
