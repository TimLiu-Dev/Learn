// Differential testing at scale: the tree-walking interpreter is the oracle for the optimised compiler.
// A mismatch is shrunk twice: by delta debugging on the text, and by shrinking the tree.
import java.util.Random

// Print a tree as Calc source, fully parenthesised so the text means exactly this tree.
fun src(e: Expr): String = when (e) {
    is Num -> e.value.toString()
    is Var -> e.name
    is Neg -> "(-${src(e.operand)})"
    is Bin -> "(${src(e.left)} ${e.at.text} ${src(e.right)})"
}

val OPS = listOf(T.PLUS to "+", T.MINUS to "-", T.STAR to "*", T.SLASH to "/", T.PERCENT to "%")
fun tok(type: T, text: String) = Token(type, text, 1, 1)

// Random trees: numbers 0..9, five operators, unary minus. "^" only with a literal exponent 0..5.
fun gen(rnd: Random, depth: Int): Expr = when {
    depth == 0 || rnd.nextInt(4) == 0 -> Num(rnd.nextInt(10))
    rnd.nextInt(8) == 0 -> Neg(gen(rnd, depth - 1), tok(T.MINUS, "-"))
    rnd.nextInt(8) == 0 -> Bin(T.CARET, gen(rnd, depth - 1), Num(rnd.nextInt(6)), tok(T.CARET, "^"))
    else -> { val (t, s) = OPS[rnd.nextInt(OPS.size)]; Bin(t, gen(rnd, depth - 1), gen(rnd, depth - 1), tok(t, s)) }
}

fun mismatch(s: String) = try { interpreted(s) != compiled(s) } catch (e: CalcError) { false }

// Smaller trees first: a child in place of its parent, then smaller numbers, then shrink inside.
fun candidates(e: Expr): List<Expr> = when (e) {
    is Num -> listOf(0, 1, e.value / 2).filter { it < e.value }.distinct().map { Num(it) }
    is Var -> emptyList()
    is Neg -> listOf(e.operand) + candidates(e.operand).map { Neg(it, e.at) }
    is Bin -> listOf(e.left, e.right) + candidates(e.left).map { Bin(e.op, it, e.right, e.at) } +
              candidates(e.right).map { Bin(e.op, e.left, it, e.at) }
}

fun shrink(start: Expr, fails: (Expr) -> Boolean): Pair<Expr, Int> {
    var e = start; var tests = 0
    while (true) {
        val next = candidates(e).firstOrNull { tests++; fails(it) } ?: return e to tests
        e = next
    }
}

// Delta debugging on characters, as in Part 1.
fun ddmin(input: String, fails: (String) -> Boolean): Pair<String, Int> {
    var s = input; var n = 2; var tests = 0
    while (s.length >= 2) {
        val chunk = (s.length + n - 1) / n
        var reduced = false
        for (start in 0 until s.length step chunk) {
            val candidate = s.removeRange(start, minOf(s.length, start + chunk))
            tests++
            if (fails(candidate)) { s = candidate; n = maxOf(n - 1, 2); reduced = true; break }
        }
        if (!reduced) { if (chunk == 1) break; n = minOf(n * 2, s.length) }
    }
    return s to tests
}

fun main() {
    for (zeroRule in listOf(false, true)) {
        Seeded.zeroRule = zeroRule
        val rnd = Random(27)
        val bad = (1..10_000).map { src(gen(rnd, 4)) }.filter { mismatch(it) }
        println("zero rule ${if (zeroRule) "on " else "off"}: 10000 random programs, ${bad.size} mismatches")
        if (bad.isEmpty()) continue
        val first = bad.first()
        println("  first:  $first")
        println("          interpreted ${interpreted(first)}, compiled ${compiled(first)}")
        val (text, t1) = ddmin(first) { mismatch(it) }
        println("  ddmin on the text, $t1 runs:   $text")
        val (tree, t2) = shrink(parse(first).result) { mismatch(src(it)) }
        println("  shrinking the tree, $t2 runs: ${src(tree)}  ->  ${interpreted(src(tree))} vs ${compiled(src(tree))}")
    }
}
