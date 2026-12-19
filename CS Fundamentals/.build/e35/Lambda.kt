// The untyped lambda calculus: three kinds of term, one rule (beta), two evaluation strategies.
sealed interface Term
data class V(val name: String) : Term
data class Lam(val param: String, val body: Term) : Term
data class App(val fn: Term, val arg: Term) : Term

fun show(t: Term): String = when (t) {
    is V -> t.name
    is Lam -> "\\${t.param}. ${show(t.body)}"
    is App -> {
        val f = if (t.fn is Lam) "(${show(t.fn)})" else show(t.fn)
        val a = if (t.arg is V) show(t.arg) else "(${show(t.arg)})"
        "$f $a"
    }
}

// term := "\\" name+ "." term | atom+        atom := name | "(" term ")"
class LambdaParser(src: String) {
    private val toks = Regex("""\\|\.|\(|\)|[A-Za-z0-9_']+""").findAll(src).map { it.value }.toList()
    private var i = 0

    fun term(): Term {
        if (toks[i] == "\\") {
            i++
            val params = mutableListOf<String>()
            while (toks[i] != ".") params += toks[i++]
            i++                                                   // skip "."
            return params.foldRight(term()) { p, body -> Lam(p, body) }
        }
        var t = atom()
        while (i < toks.size && toks[i] != ")") t = App(t, if (toks[i] == "\\") term() else atom())
        return t                                                  // application is left-associative
    }

    private fun atom(): Term = if (toks[i] == "(") { i++; term().also { i++ } } else V(toks[i++])
}

fun parse(src: String): Term = LambdaParser(src).term()

fun freeVars(t: Term): Set<String> = when (t) {
    is V -> setOf(t.name)
    is Lam -> freeVars(t.body) - t.param
    is App -> freeVars(t.fn) + freeVars(t.arg)
}

// t[x := s], capture-avoiding: rename a binder that would capture a free variable of s.
fun subst(t: Term, x: String, s: Term): Term = when (t) {
    is V -> if (t.name == x) s else t
    is App -> App(subst(t.fn, x, s), subst(t.arg, x, s))
    is Lam -> when {
        t.param == x -> t                                         // x is shadowed: stop
        t.param !in freeVars(s) -> Lam(t.param, subst(t.body, x, s))
        else -> {
            var fresh = t.param + "'"
            while (fresh in freeVars(s) || fresh in freeVars(t.body)) fresh += "'"
            Lam(fresh, subst(subst(t.body, t.param, V(fresh)), x, s))
        }
    }
}

// Normal order: reduce the leftmost, outermost redex first, even under a lambda.
fun stepNormal(t: Term): Term? = when (t) {
    is V -> null
    is Lam -> stepNormal(t.body)?.let { Lam(t.param, it) }
    is App -> if (t.fn is Lam) subst(t.fn.body, t.fn.param, t.arg)
              else stepNormal(t.fn)?.let { App(it, t.arg) } ?: stepNormal(t.arg)?.let { App(t.fn, it) }
}

// Call-by-value: evaluate the function, then the argument, then substitute. Never inside a lambda.
fun stepCbv(t: Term): Term? {
    if (t !is App) return null                                    // lambdas (and free names) are values
    if (t.fn is App) return stepCbv(t.fn)?.let { App(it, t.arg) }
    if (t.arg is App) return stepCbv(t.arg)?.let { App(t.fn, it) }
    return if (t.fn is Lam) subst(t.fn.body, t.fn.param, t.arg) else null
}

fun run(t: Term, step: (Term) -> Term?, limit: Int = 1000): Pair<Term, Int> {
    var cur = t
    repeat(limit) { n -> cur = step(cur) ?: return cur to n }
    return cur to -1                                              // -1: gave up
}

fun church(n: Int): Term = Lam("f", Lam("x", (1..n).fold(V("x") as Term) { acc, _ -> App(V("f"), acc) }))
fun unchurch(t: Term): Int? {                                     // \f. \x. f (f ... (f x))
    val body = ((t as? Lam)?.body as? Lam)?.body ?: return null
    var n = 0
    var cur = body
    while (cur is App && cur.fn == V("f")) { n++; cur = cur.arg }
    return if (cur == V("x")) n else null
}

fun main() {
    val defs = mapOf(
        "plus" to parse("\\m n f x. m f (n f x)"),
        "times" to parse("\\m n f. m (n f)"),
        "K" to parse("\\x y. x"),
        "I" to parse("\\x. x"),
        "omega" to parse("(\\x. x x) (\\x. x x)"),
    )
    fun expand(t: Term): Term = when (t) {                        // replace names by their definitions
        is V -> defs[t.name] ?: Regex("[0-9]+").matchEntire(t.name)?.let { church(t.name.toInt()) } ?: t
        is Lam -> Lam(t.param, expand(t.body))
        is App -> App(expand(t.fn), expand(t.arg))
    }

    println("capture: (\\x y. x) y  ->  ${show(stepNormal(parse("(\\x y. x) y"))!!)}")
    println("church 2 = ${show(church(2))}")
    for (src in listOf("plus 2 3", "times 2 3", "times 3 (plus 2 2)")) {
        val (nf, steps) = run(expand(parse(src)), ::stepNormal)
        println("$src  ->  ${show(nf)}  (normal order, $steps steps) = ${unchurch(nf)}")
    }
    val (weak, s) = run(expand(parse("plus 2 3")), ::stepCbv)
    println("plus 2 3, call-by-value stops at a lambda after $s steps: ${show(weak).take(48)}...")
    for ((name, step) in listOf("normal order" to ::stepNormal, "call-by-value" to ::stepCbv)) {
        val (r, n) = run(expand(parse("K I omega")), step)
        println("K I omega, $name: " + if (n < 0) "gave up after 1000 steps" else "${show(r)} in $n steps")
    }
}
