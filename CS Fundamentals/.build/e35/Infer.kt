// Hindley-Milner type inference: fresh type variables, unification with an occurs check, let-polymorphism.
sealed interface Ty
data class TVar(val id: Int) : Ty
data class TCon(val name: String) : Ty
data class TFun(val from: Ty, val to: Ty) : Ty
data class Scheme(val vars: Set<Int>, val type: Ty)                  // "for all vars. type"

sealed interface Expr
data class ENum(val n: Int) : Expr
data class EBool(val b: Boolean) : Expr
data class EVar(val name: String) : Expr
data class ELam(val param: String, val body: Expr) : Expr
data class EApp(val fn: Expr, val arg: Expr) : Expr
data class ELet(val name: String, val value: Expr, val body: Expr) : Expr
data class EIf(val cond: Expr, val then: Expr, val els: Expr) : Expr

class TypeError(message: String) : Exception(message)

// expr := "\" name+ "." expr | "let" name "=" expr "in" expr | "if" expr "then" expr "else" expr | atom+
class ExprParser(src: String) {
    private val toks = Regex("""\\|\.|\(|\)|=|[A-Za-z0-9_]+""").findAll(src).map { it.value }.toList() + "<end>"
    private var i = 0
    private fun eat(s: String) { if (toks[i++] != s) throw TypeError("expected $s at token ${i - 1}") }

    fun expr(): Expr = when (toks[i]) {
        "\\" -> { i++; val ps = mutableListOf<String>(); while (toks[i] != ".") ps += toks[i++]; i++; ps.foldRight(expr()) { p, b -> ELam(p, b) } }
        "let" -> { i++; val x = toks[i++]; eat("="); val v = expr(); eat("in"); ELet(x, v, expr()) }
        "if" -> { i++; val c = expr(); eat("then"); val t = expr(); eat("else"); EIf(c, t, expr()) }
        else -> { var e = atom(); while (startsAtom()) e = EApp(e, atom()); e }
    }
    private fun startsAtom() = toks[i] !in setOf(")", "in", "then", "else", "<end>")
    private fun atom(): Expr {
        val t = toks[i++]
        return when {
            t == "(" -> expr().also { eat(")") }
            t == "true" || t == "false" -> EBool(t == "true")
            t[0].isDigit() -> ENum(t.toInt())
            t == "\\" || t == "let" || t == "if" -> { i--; expr() }    // a lambda as the last argument
            else -> EVar(t)
        }
    }
}

class Infer(private val trace: Boolean = false) {
    private val subst = HashMap<Int, Ty>()                           // solved type variables
    private var next = 0
    private fun fresh() = TVar(next++)

    fun resolve(t: Ty): Ty = when (t) {                              // apply the substitution all the way down
        is TVar -> subst[t.id]?.let { resolve(it) } ?: t
        is TFun -> TFun(resolve(t.from), resolve(t.to))
        is TCon -> t
    }

    private fun occurs(id: Int, t: Ty): Boolean = when (val r = resolve(t)) {
        is TVar -> r.id == id
        is TFun -> occurs(id, r.from) || occurs(id, r.to)
        is TCon -> false
    }

    fun unify(a: Ty, b: Ty) {
        val x = resolve(a); val y = resolve(b)
        when {
            x == y -> {}
            x is TVar -> bind(x, y)
            y is TVar -> bind(y, x)
            x is TFun && y is TFun -> { unify(x.from, y.from); unify(x.to, y.to) }
            else -> throw TypeError("cannot unify ${pretty(x, y)}")
        }
    }

    private fun bind(v: TVar, t: Ty) {
        if (occurs(v.id, t)) throw TypeError("infinite type ${pretty(v, t, sep = " = ")}")   // the occurs check
        if (trace) println("    t${v.id} := ${raw(t)}")
        subst[v.id] = t
    }

    private fun freeVars(t: Ty): Set<Int> = when (val r = resolve(t)) {
        is TVar -> setOf(r.id)
        is TFun -> freeVars(r.from) + freeVars(r.to)
        is TCon -> emptySet()
    }

    private fun generalize(env: Map<String, Scheme>, t: Ty): Scheme {
        val inEnv = env.values.flatMap { s -> freeVars(s.type) - s.vars }.toSet()
        return Scheme(freeVars(t) - inEnv, resolve(t))
    }

    private fun instantiate(s: Scheme): Ty {
        val fresh = s.vars.associateWith { fresh() }
        fun go(t: Ty): Ty = when (t) {
            is TVar -> fresh[t.id] ?: t
            is TFun -> TFun(go(t.from), go(t.to))
            is TCon -> t
        }
        return go(s.type)
    }

    fun infer(env: Map<String, Scheme>, e: Expr): Ty = when (e) {
        is ENum -> INT
        is EBool -> BOOL
        is EVar -> instantiate(env[e.name] ?: throw TypeError("unbound variable ${e.name}"))
        is ELam -> {
            val a = fresh()                                          // the parameter's type: unknown for now
            TFun(a, infer(env + (e.param to Scheme(emptySet(), a)), e.body))
        }
        is EApp -> {
            val f = infer(env, e.fn)
            val x = infer(env, e.arg)
            val r = fresh()
            unify(f, TFun(x, r))                                     // f must be a function from x's type to something
            r
        }
        is ELet -> {
            val v = infer(env, e.value)
            infer(env + (e.name to generalize(env, v)), e.body)      // let-polymorphism happens here
        }
        is EIf -> {
            unify(infer(env, e.cond), BOOL)
            val t = infer(env, e.then)
            unify(t, infer(env, e.els))
            t
        }
    }

    companion object {
        val INT = TCon("int")
        val BOOL = TCon("bool")
        val BUILTINS = mapOf(
            "add" to Scheme(emptySet(), TFun(INT, TFun(INT, INT))),
            "iszero" to Scheme(emptySet(), TFun(INT, BOOL)),
        )

        fun raw(t: Ty): String = when (t) {                          // t3, for the trace
            is TVar -> "t${t.id}"
            is TCon -> t.name
            is TFun -> (if (t.from is TFun) "(${raw(t.from)})" else raw(t.from)) + " -> " + raw(t.to)
        }

        fun pretty(vararg ts: Ty, sep: String = " with "): String {   // 'a, 'b ... in order of appearance
            val names = LinkedHashMap<Int, String>()
            fun go(t: Ty): String = when (t) {
                is TVar -> names.getOrPut(t.id) { "'" + ('a' + names.size) }
                is TCon -> t.name
                is TFun -> (if (t.from is TFun) "(${go(t.from)})" else go(t.from)) + " -> " + go(t.to)
            }
            return ts.joinToString(sep) { go(it) }
        }

        fun typeOf(src: String, trace: Boolean = false): String = try {
            val inf = Infer(trace)
            pretty(inf.resolve(inf.infer(BUILTINS, ExprParser(src).expr())))
        } catch (e: TypeError) {
            "type error: ${e.message}"
        }
    }
}

fun main() {
    println("trace for \\f. \\x. f (f x):")
    println("  : ${Infer.typeOf("\\f. \\x. f (f x)", trace = true)}")
    for (src in listOf(
        "\\x. x",
        "\\f. \\g. \\x. f (g x)",
        "\\x. add x 1",
        "let id = \\x. x in if id true then id 1 else 0",
        "(\\id. if id true then id 1 else 0) (\\x. x)",
        "\\x. x x",
        "let twice = \\f. \\x. f (f x) in twice twice (add 1) 0",
        "if iszero 0 then 1 else false",
    )) println("${src.padEnd(56)} : ${Infer.typeOf(src)}")
}
