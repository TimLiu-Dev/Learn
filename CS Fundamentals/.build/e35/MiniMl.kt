// MiniML: a tiny ML-like language. Parse, infer a type (Hindley-Milner), and only then evaluate.
sealed interface Ty
data class TVar(val id: Int) : Ty
data class TCon(val name: String) : Ty
data class TFun(val from: Ty, val to: Ty) : Ty
data class Scheme(val vars: Set<Int>, val type: Ty)
val INT = TCon("int")
val BOOL = TCon("bool")

sealed interface Expr
data class ENum(val n: Int) : Expr
data class EBool(val b: Boolean) : Expr
data class EVar(val name: String) : Expr
data class ELam(val param: String, val body: Expr) : Expr
data class EApp(val fn: Expr, val arg: Expr) : Expr
data class ELet(val rec: Boolean, val name: String, val value: Expr, val body: Expr) : Expr
data class EIf(val cond: Expr, val then: Expr, val els: Expr) : Expr
data class EBin(val op: String, val left: Expr, val right: Expr) : Expr

class MlError(message: String) : Exception(message)

// expr := "\" name+ "." expr | "let" ["rec"] name name* "=" expr "in" expr | "if" expr "then" expr "else" expr | cmp
// cmp  := sum (("<" | "==") sum)?    sum := prod (("+" | "-") prod)*    prod := app ("*" app)*    app := atom+
class Parser(src: String) {
    private val toks = Regex("""==|[\\.()=<+\-*]|[A-Za-z0-9_]+|\S""").findAll(src).map { it.value }.toList() + "<end>"
    private var i = 0
    private fun eat(s: String) { if (toks[i] != s) throw MlError("expected '$s' but found '${toks[i]}'"); i++ }

    fun program(): Expr = expr().also { eat("<end>") }

    private fun expr(): Expr = when (toks[i]) {
        "\\" -> { i++; val ps = names(); eat("."); ps.foldRight(expr()) { p, b -> ELam(p, b) } }
        "let" -> {
            i++
            val rec = toks[i] == "rec"
            if (rec) i++
            val (name, params) = names().let { it.first() to it.drop(1) }      // let f x y = ... is let f = \x y. ...
            eat("=")
            val value = params.foldRight(expr()) { p, b -> ELam(p, b) }
            eat("in")
            ELet(rec, name, value, expr())
        }
        "if" -> { i++; val c = expr(); eat("then"); val t = expr(); eat("else"); EIf(c, t, expr()) }
        else -> cmp()
    }
    private fun names() = buildList { while (toks[i].first().isLetter()) add(toks[i++]) }.ifEmpty { throw MlError("expected a name") }
    private fun cmp(): Expr {
        val l = sum()
        return if (toks[i] == "<" || toks[i] == "==") { val op = toks[i++]; EBin(op, l, sum()) } else l
    }
    private fun sum(): Expr {
        var l = prod()
        while (toks[i] == "+" || toks[i] == "-") { val op = toks[i++]; l = EBin(op, l, prod()) }
        return l
    }
    private fun prod(): Expr {
        var l = app()
        while (toks[i] == "*") { i++; l = EBin("*", l, app()) }
        return l
    }
    private fun app(): Expr {
        var e = atom()
        while (toks[i] == "(" || toks[i] == "\\" || toks[i].first().isLetterOrDigit() && toks[i] !in STOP) e = EApp(e, atom())
        return e
    }
    private fun atom(): Expr {
        val t = toks[i++]
        return when {
            t == "(" -> expr().also { eat(")") }
            t == "\\" -> { i--; expr() }
            t == "true" || t == "false" -> EBool(t == "true")
            t.first().isDigit() -> ENum(t.toInt())
            t.first().isLetter() && t !in KEYWORDS -> EVar(t)
            else -> throw MlError("unexpected '$t'")
        }
    }
    companion object {
        val STOP = setOf("let", "rec", "in", "if", "then", "else")      // words that end an application
        val KEYWORDS = STOP + setOf("true", "false")
    }
}

class Infer {
    private val subst = HashMap<Int, Ty>()
    private var next = 0
    private fun fresh() = TVar(next++)

    fun resolve(t: Ty): Ty = when (t) {
        is TVar -> subst[t.id]?.let { resolve(it) } ?: t
        is TFun -> TFun(resolve(t.from), resolve(t.to))
        is TCon -> t
    }
    private fun freeVars(t: Ty): Set<Int> = when (val r = resolve(t)) {
        is TVar -> setOf(r.id)
        is TFun -> freeVars(r.from) + freeVars(r.to)
        is TCon -> emptySet()
    }
    private fun unify(a: Ty, b: Ty) {
        val x = resolve(a); val y = resolve(b)
        when {
            x == y -> {}
            x is TVar || y is TVar -> {
                val (v, t) = if (x is TVar) x to y else y as TVar to x
                if (v.id in freeVars(t)) throw MlError("infinite type ${show(v, t, sep = " = ")}")
                subst[v.id] = t
            }
            x is TFun && y is TFun -> { unify(x.from, y.from); unify(x.to, y.to) }
            else -> throw MlError("cannot unify ${show(x, y)}")
        }
    }
    private fun generalize(env: Map<String, Scheme>, t: Ty) =
        Scheme(freeVars(t) - env.values.flatMap { freeVars(it.type) - it.vars }.toSet(), resolve(t))
    private fun instantiate(s: Scheme): Ty {
        val m = s.vars.associateWith { fresh() }
        fun go(t: Ty): Ty = when (t) { is TVar -> m[t.id] ?: t; is TFun -> TFun(go(t.from), go(t.to)); is TCon -> t }
        return go(s.type)
    }

    fun infer(env: Map<String, Scheme>, e: Expr): Ty = when (e) {
        is ENum -> INT
        is EBool -> BOOL
        is EVar -> instantiate(env[e.name] ?: throw MlError("unbound variable ${e.name}"))
        is ELam -> fresh().let { a -> TFun(a, infer(env + (e.param to Scheme(emptySet(), a)), e.body)) }
        is EApp -> fresh().also { r -> unify(infer(env, e.fn), TFun(infer(env, e.arg), r)) }
        is ELet -> {
            val v = if (!e.rec) infer(env, e.value) else {
                val self = fresh()                                    // recursive uses see one, unknown, monotype
                infer(env + (e.name to Scheme(emptySet(), self)), e.value).also { unify(self, it) }
            }
            infer(env + (e.name to generalize(env, v)), e.body)
        }
        is EIf -> {
            unify(infer(env, e.cond), BOOL)
            infer(env, e.then).also { unify(it, infer(env, e.els)) }
        }
        is EBin -> {
            unify(infer(env, e.left), INT)
            unify(infer(env, e.right), INT)
            if (e.op == "<" || e.op == "==") BOOL else INT
        }
    }
}

fun show(vararg ts: Ty, sep: String = " with "): String {
    val names = LinkedHashMap<Int, String>()
    fun go(t: Ty): String = when (t) {
        is TVar -> names.getOrPut(t.id) { "'" + ('a' + names.size) }
        is TCon -> t.name
        is TFun -> (if (t.from is TFun) "(${go(t.from)})" else go(t.from)) + " -> " + go(t.to)
    }
    return ts.joinToString(sep) { go(it) }
}

// Values: Int, Boolean, or a closure. The evaluator trusts the type checker and has no type errors of its own.
class Closure(val param: String, val body: Expr, val env: Map<String, Any>)

fun eval(e: Expr, env: Map<String, Any>): Any = when (e) {
    is ENum -> e.n
    is EBool -> e.b
    is EVar -> env.getValue(e.name)
    is ELam -> Closure(e.param, e.body, env)
    is EApp -> {
        val f = eval(e.fn, env) as Closure
        eval(f.body, f.env + (f.param to eval(e.arg, env)))
    }
    is ELet -> if (!e.rec) eval(e.body, env + (e.name to eval(e.value, env))) else {
        val recEnv = HashMap(env)                                     // the closure captures recEnv itself,
        recEnv[e.name] = eval(e.value, recEnv)                        // so it can see its own name
        eval(e.body, recEnv)
    }
    is EIf -> if (eval(e.cond, env) as Boolean) eval(e.then, env) else eval(e.els, env)
    is EBin -> {
        val a = eval(e.left, env) as Int
        val b = eval(e.right, env) as Int
        when (e.op) { "+" -> a + b; "-" -> a - b; "*" -> a * b; "<" -> a < b; else -> a == b }
    }
}

fun run(src: String): String = try {
    val ast = Parser(src).program()
    val inf = Infer()
    val type = show(inf.resolve(inf.infer(emptyMap(), ast)))
    val v = eval(ast, emptyMap())
    "$type = ${if (v is Closure) "<fun>" else v}"
} catch (e: MlError) {
    "error: ${e.message}"
}

fun main() {
    for (src in listOf(
        "let rec fact n = if n < 1 then 1 else n * fact (n - 1) in fact 10",
        "let rec fib n = if n < 2 then n else fib (n - 1) + fib (n - 2) in fib 20",
        "let compose f g x = f (g x) in compose",
        "let id x = x in if id true then id 7 else 0",
        "let twice f x = f (f x) in twice (twice (\\x. x * 2)) 1",
        "let rec loop x = loop x in loop",
        "\\x. x + true",
        "(\\f. f 1) 5",
        "let rec len n = if n == 0 then 0 else 1 + len in len 3",
        "let x = 1 in y",
        "let f = 1 in f (",
    )) println("$src\n  : ${run(src)}")
}
