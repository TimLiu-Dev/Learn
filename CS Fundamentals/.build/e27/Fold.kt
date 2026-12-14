// An optimiser someone added to Calc, between the parser and the compiler. It folds constants
// and simplifies. It has two seeded bugs, each behind a switch so you can turn it off.
object Seeded { var zeroRule = true; var pow2Table = true }

private val POW2 = IntArray(31) { 1 shl it }          // 2^0 .. 2^30, a "fast path" for 2 ^ n

fun optimize(e: Expr): Expr = when (e) {
    is Num, is Var -> e
    is Neg -> when (val inner = optimize(e.operand)) {
        is Num -> Num(-inner.value)
        else -> Neg(inner, e.at)
    }
    is Bin -> {
        val l = optimize(e.left)
        val r = optimize(e.right)
        when {
            Seeded.zeroRule && e.op == T.STAR && (l == Num(0) || r == Num(0)) -> Num(0)        // x * 0 = 0
            Seeded.pow2Table && e.op == T.CARET && l == Num(2) && r is Num && r.value >= 0 -> Num(POW2[r.value])
            l is Num && r is Num ->
                try { Num(arith(e.op, l.value, r.value, e.at.at)) }
                catch (err: CalcError) { Bin(e.op, l, r, e.at) }                         // 1 / 0 fails at run time
            else -> Bin(e.op, l, r, e.at)
        }
    }
}

fun optimize(p: Program) = Program(p.lets.map { Let(it.name, optimize(it.value)) }, optimize(p.result))

// The two back ends as one-line pipelines, each returning its value or its error as text.
fun outcome(run: () -> Int): String = try { run().toString() } catch (e: CalcError) { "CalcError: ${e.message}" }
fun interpreted(src: String) = outcome { interpret(parse(src)) }
fun compiled(src: String) = outcome { execute(Compiler().compile(optimize(parse(src)))) }
