// The simply typed lambda calculus with Int and Bool: typing rules, small-step rules, and a soundness test.
import java.util.Random

sealed interface Type
object TInt : Type { override fun toString() = "Int" }
object TBool : Type { override fun toString() = "Bool" }
data class Fn(val from: Type, val to: Type) : Type {
    override fun toString() = (if (from is Fn) "($from)" else "$from") + " -> $to"
}

sealed interface Term
data class Lit(val n: Int) : Term
data class BoolLit(val b: Boolean) : Term
data class Var(val name: String) : Term
data class Lam(val param: String, val type: Type, val body: Term) : Term
data class App(val fn: Term, val arg: Term) : Term
data class Add(val left: Term, val right: Term) : Term
data class IsZero(val arg: Term) : Term
data class If(val cond: Term, val then: Term, val els: Term) : Term

fun show(t: Term): String = when (t) {
    is Lit -> "${t.n}"
    is BoolLit -> "${t.b}"
    is Var -> t.name
    is Lam -> "\\${t.param}:${t.type}. ${show(t.body)}"
    is App -> "${wrap(t.fn)} ${wrap(t.arg)}"
    is Add -> "${wrap(t.left)} + ${wrap(t.right)}"
    is IsZero -> "iszero ${wrap(t.arg)}"
    is If -> "if ${show(t.cond)} then ${show(t.then)} else ${show(t.els)}"
}
fun wrap(t: Term) = if (t is Lit || t is BoolLit || t is Var) show(t) else "(${show(t)})"

class TypeError(message: String) : Exception(message)

// One branch per typing rule. buggyIf = true seeds a wrong rule: "if has the type of its then-branch".
fun typeOf(t: Term, env: Map<String, Type> = emptyMap(), buggyIf: Boolean = false): Type {
    fun ty(u: Term, e: Map<String, Type> = env) = typeOf(u, e, buggyIf)
    return when (t) {
        is Lit -> TInt                                                       // T-Int
        is BoolLit -> TBool                                                  // T-Bool
        is Var -> env[t.name] ?: throw TypeError("unbound variable ${t.name}")   // T-Var
        is Lam -> Fn(t.type, ty(t.body, env + (t.param to t.type)))          // T-Abs
        is App -> {                                                          // T-App
            val f = ty(t.fn); val a = ty(t.arg)
            if (f !is Fn) throw TypeError("applying a non-function of type $f")
            if (f.from != a) throw TypeError("argument has type $a, expected ${f.from}")
            f.to
        }
        is Add -> {                                                          // T-Add
            if (ty(t.left) != TInt || ty(t.right) != TInt) throw TypeError("+ needs Int operands")
            TInt
        }
        is IsZero -> if (ty(t.arg) == TInt) TBool else throw TypeError("iszero needs an Int")
        is If -> {                                                           // T-If
            val c = ty(t.cond)
            if (c != TBool) throw TypeError("if condition must be Bool, found $c")
            val a = ty(t.then)
            if (buggyIf) return a
            val b = ty(t.els)
            if (a != b) throw TypeError("if branches differ: $a vs $b")
            a
        }
    }
}

fun isValue(t: Term) = t is Lit || t is BoolLit || t is Lam

// Closed programs only substitute closed values, so no binder can capture anything here.
fun subst(t: Term, x: String, v: Term): Term = when (t) {
    is Var -> if (t.name == x) v else t
    is Lam -> if (t.param == x) t else Lam(t.param, t.type, subst(t.body, x, v))
    is App -> App(subst(t.fn, x, v), subst(t.arg, x, v))
    is Add -> Add(subst(t.left, x, v), subst(t.right, x, v))
    is IsZero -> IsZero(subst(t.arg, x, v))
    is If -> If(subst(t.cond, x, v), subst(t.then, x, v), subst(t.els, x, v))
    else -> t
}

// One small step, call-by-value. null means: no rule applies (a value, or stuck).
fun step(t: Term): Term? = when (t) {
    is App -> when {
        !isValue(t.fn) -> step(t.fn)?.let { App(it, t.arg) }                 // E-App1
        !isValue(t.arg) -> step(t.arg)?.let { App(t.fn, it) }                // E-App2
        t.fn is Lam -> subst(t.fn.body, t.fn.param, t.arg)                   // E-AppAbs (beta)
        else -> null
    }
    is Add -> when {
        !isValue(t.left) -> step(t.left)?.let { Add(it, t.right) }
        !isValue(t.right) -> step(t.right)?.let { Add(t.left, it) }
        t.left is Lit && t.right is Lit -> Lit(t.left.n + t.right.n)         // E-Add
        else -> null
    }
    is IsZero -> when {
        !isValue(t.arg) -> step(t.arg)?.let { IsZero(it) }
        t.arg is Lit -> BoolLit(t.arg.n == 0)
        else -> null
    }
    is If -> when (t.cond) {
        BoolLit(true) -> t.then                                              // E-IfTrue
        BoolLit(false) -> t.els                                              // E-IfFalse
        else -> if (isValue(t.cond)) null else step(t.cond)?.let { If(it, t.then, t.els) }  // E-If
    }
    else -> null
}

// Random terms, most of them ill-typed: the type checker has to sort them out.
class Gen(seed: Int) {
    private val r = Random(seed.toLong())                            // java.util.Random: same numbers as the Java version
    private var fresh = 0
    fun type(): Type = when (r.nextInt(4)) { 0, 1 -> TInt; 2 -> TBool; else -> Fn(TInt, TInt) }
    fun term(depth: Int, vars: List<String> = emptyList()): Term {
        val k = if (depth == 0) r.nextInt(3) else r.nextInt(8)
        return when (k) {
            0 -> Lit(r.nextInt(3))
            1 -> BoolLit(r.nextBoolean())
            2 -> if (vars.isEmpty()) Lit(1) else Var(vars[r.nextInt(vars.size)])
            3 -> "x${fresh++}".let { Lam(it, type(), term(depth - 1, vars + it)) }
            4, 5 -> App(term(depth - 1, vars), term(depth - 1, vars))
            6 -> if (r.nextBoolean()) Add(term(depth - 1, vars), term(depth - 1, vars)) else IsZero(term(depth - 1, vars))
            else -> If(term(depth - 1, vars), term(depth - 1, vars), term(depth - 1, vars))
        }
    }

    // Type-directed: builds a closed term of type ty, so every one of them is well-typed.
    fun typed(ty: Type, depth: Int, env: List<Pair<String, Type>> = emptyList()): Term {
        val vars = env.filter { it.second == ty }.map { Var(it.first) }
        if (vars.isNotEmpty() && r.nextInt(3) == 0) return vars[r.nextInt(vars.size)]
        if (depth == 0 || r.nextInt(4) == 0) return when (ty) {
            TInt -> Lit(r.nextInt(3))
            TBool -> BoolLit(r.nextBoolean())
            is Fn -> "x${fresh++}".let { Lam(it, ty.from, typed(ty.to, 0, env + (it to ty.from))) }
        }
        return when (r.nextInt(3)) {
            0 -> type().let { a -> App(typed(Fn(a, ty), depth - 1, env), typed(a, depth - 1, env)) }
            1 -> If(typed(TBool, depth - 1, env), typed(ty, depth - 1, env), typed(ty, depth - 1, env))
            else -> when (ty) {
                TInt -> Add(typed(TInt, depth - 1, env), typed(TInt, depth - 1, env))
                TBool -> IsZero(typed(TInt, depth - 1, env))
                is Fn -> "x${fresh++}".let { Lam(it, ty.from, typed(ty.to, depth - 1, env + (it to ty.from))) }
            }
        }
    }
}

fun typeOrNull(t: Term, buggyIf: Boolean = false) = try { typeOf(t, buggyIf = buggyIf) } catch (e: TypeError) { null }

fun main() {
    val inc = App(Lam("x", TInt, Add(Var("x"), Lit(1))), Lit(41))
    val bad = If(Lit(1), Lit(2), Lit(3))
    for (t in listOf(inc, bad)) {
        val ty = try { "${typeOf(t)}" } catch (e: TypeError) { "type error: ${e.message}" }
        val trace = generateSequence(t) { step(it) }.toList()
        val end = if (isValue(trace.last())) "" else "   STUCK"
        println("${show(t)} : $ty\n  ${trace.joinToString(" -> ") { show(it) }}$end")
    }

    var programs = 0; var steps = 0; var progressFail = 0; var preserveFail = 0
    val gen = Gen(42)
    repeat(100_000) {
        val want = gen.type()
        var t = gen.typed(want, 5)
        check(typeOf(t) == want)
        programs++
        while (!isValue(t)) {
            t = step(t) ?: run { progressFail++; break }                     // progress
            steps++
            if (typeOrNull(t) != want) { preserveFail++; break }             // preservation
        }
    }
    println("$programs random well-typed programs (seed 42), run to a value:")
    println("  $steps steps checked: progress failures $progressFail, preservation failures $preserveFail")
    var illTyped = 0; var stuck = 0; var fine = 0
    repeat(100_000) {
        var t = gen.term(4)
        if (typeOrNull(t) != null) return@repeat
        illTyped++
        var n = 0
        while (n++ < 100) t = step(t) ?: break
        if (isValue(t)) fine++ else if (n <= 100) stuck++
    }
    println("$illTyped random ill-typed programs: $stuck got stuck, $fine reached a value anyway, ${illTyped - stuck - fine} still running after 100 steps")

    val bugGen = Gen(7)
    var smallest: Pair<Term, Term>? = null
    repeat(200_000) {
        val t = bugGen.term(3)
        val ty = typeOrNull(t, buggyIf = true) ?: return@repeat
        val next = step(t) ?: return@repeat
        val after = typeOrNull(next, buggyIf = true) ?: return@repeat
        val best = smallest
        if (after != ty && (best == null || show(t).length < show(best.first).length)) smallest = t to next
    }
    smallest?.let { (t, next) ->
        println("with the buggy T-If rule, smallest preservation failure found:")
        println("  ${show(t)} : ${typeOrNull(t, true)}  ->  ${show(next)} : ${typeOrNull(next, true)}")
    }
}
