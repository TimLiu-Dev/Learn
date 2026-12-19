// The middle end: lower the tree to three-address code in basic blocks, then optimise it.
import java.util.IdentityHashMap

sealed interface Opnd
data class K(val value: Int) : Opnd { override fun toString() = "$value" }      // a constant
data class Vr(val name: String) : Opnd { override fun toString() = name }       // a variable or temporary

sealed interface Ins                                                            // at most one operator each
data class Copy(val dst: String, val src: Opnd) : Ins { override fun toString() = "$dst = $src" }
data class BinI(val dst: String, val op: String, val a: Opnd, val b: Opnd) : Ins { override fun toString() = "$dst = $a $op $b" }
data class UnI(val dst: String, val op: String, val a: Opnd) : Ins { override fun toString() = "$dst = $op$a" }
data class CallI(val dst: String, val fn: String, val args: List<Opnd>) : Ins { override fun toString() = "$dst = call $fn(${args.joinToString()})" }
data class PrintI(val a: Opnd, val bool: Boolean) : Ins { override fun toString() = "print $a" }

sealed interface Term                                                           // how a block ends
data class Jump(val to: String) : Term { override fun toString() = "goto $to" }
data class Branch(val cond: Opnd, val t: String, val f: String) : Term { override fun toString() = "if $cond goto $t else $f" }
data class Ret(val value: Opnd) : Term { override fun toString() = "return $value" }

class Block(val label: String, val ins: MutableList<Ins> = mutableListOf(), var term: Term? = null)
class IrFun(val name: String, val params: List<Param>, val ret: String, val blocks: MutableList<Block>) {
    fun block(label: String) = blocks.first { it.label == label }
    fun succ(b: Block): List<String> = when (val t = b.term) { is Jump -> listOf(t.to); is Branch -> listOf(t.t, t.f); else -> emptyList() }
    fun size() = blocks.sumOf { it.ins.size + 1 }
    override fun toString() = "fun $name(${params.joinToString { it.name }})\n" +
        blocks.joinToString("") { b -> "${b.label}:\n" + (b.ins + b.term).joinToString("") { "  $it\n" } }
}

fun uses(i: Ins): List<Opnd> = when (i) {
    is Copy -> listOf(i.src); is BinI -> listOf(i.a, i.b); is UnI -> listOf(i.a); is CallI -> i.args; is PrintI -> listOf(i.a)
}
fun uses(t: Term?): List<Opnd> = when (t) { is Branch -> listOf(t.cond); is Ret -> listOf(t.value); else -> emptyList() }
fun def(i: Ins): String? = when (i) { is Copy -> i.dst; is BinI -> i.dst; is UnI -> i.dst; is CallI -> i.dst; is PrintI -> null }

// ---- Lowering: one walk over the tree, appending to the current block ----
class Lower(private val f: Fun, private val types: IdentityHashMap<Expr, String>) {
    private val blocks = mutableListOf(Block("entry"))
    private var cur = blocks[0]
    private var temps = 0
    private var labels = 0
    private val scopes = ArrayDeque<HashMap<String, String>>()    // source name -> IR name
    private val used = HashSet<String>()

    fun lower(): IrFun {
        scopes.addLast(HashMap())
        f.params.forEach { declare(it.name) }
        f.body.forEach(::stmt)
        if (cur.term == null) cur.term = Ret(K(0))                    // only reachable if the checker was skipped
        val fn = IrFun(f.name, f.params, f.ret, blocks)
        removeUnreachable(fn)
        return fn
    }

    private fun declare(name: String): String {
        var ir = name
        var n = 1
        while (!used.add(ir)) ir = "$name.${++n}"                       // a shadowing variable gets its own name
        scopes.last()[name] = ir
        return ir
    }
    private fun resolve(name: String) = scopes.reversed().firstNotNullOf { it[name] }
    private fun temp() = "t${++temps}"
    private fun newBlock() = Block("L${++labels}")
    private fun start(b: Block) { blocks += b; cur = b }
    private fun end(t: Term) { if (cur.term == null) cur.term = t }
    private fun emit(i: Ins) { cur.ins += i }
    private fun block(stmts: List<Stmt>) { scopes.addLast(HashMap()); stmts.forEach(::stmt); scopes.removeLast() }

    private fun stmt(s: Stmt) {
        when (s) {
            is VarDecl -> { val v = expr(s.init); emit(Copy(declare(s.name), v)) }
            is Assign -> emit(Copy(resolve(s.name), expr(s.value)))
            is Print -> emit(PrintI(expr(s.value), types[s.value] == "bool"))
            is Return -> { end(Ret(expr(s.value))); start(newBlock()) }   // code after a return lands in a dead block
            is If -> {
                val c = expr(s.cond)
                val then = newBlock()
                val els = if (s.els.isEmpty()) null else newBlock()
                val join = newBlock()
                end(Branch(c, then.label, (els ?: join).label))
                start(then); block(s.then); end(Jump(join.label))
                if (els != null) { start(els); block(s.els); end(Jump(join.label)) }
                start(join)
            }
            is While -> {
                val head = newBlock(); val body = newBlock(); val exit = newBlock()
                end(Jump(head.label))
                start(head); end(Branch(expr(s.cond), body.label, exit.label))
                start(body); block(s.body); end(Jump(head.label))
                start(exit)
            }
        }
    }

    private fun expr(e: Expr): Opnd = when (e) {
        is IntLit -> K(e.value)
        is BoolLit -> K(if (e.value) 1 else 0)                        // the JVM stores booleans as ints too
        is Name -> Vr(resolve(e.name))
        is Unary -> { val a = expr(e.operand); Vr(temp().also { emit(UnI(it, e.op, a)) }) }
        is Binary -> { val a = expr(e.left); val b = expr(e.right); Vr(temp().also { emit(BinI(it, e.op, a, b)) }) }
        is Call -> { val args = e.args.map(::expr); Vr(temp().also { emit(CallI(it, e.name, args)) }) }
    }
}

// ---- Optimisations ----
fun eval(op: String, a: Int, b: Int): Int? = when (op) {
    "+" -> a + b; "-" -> a - b; "*" -> a * b                            // wraps on overflow, exactly like iadd/imul
    "/" -> if (b == 0) null else a / b; "%" -> if (b == 0) null else a % b   // leave a division by zero for run time
    "==" -> if (a == b) 1 else 0; "!=" -> if (a != b) 1 else 0
    "<" -> if (a < b) 1 else 0; "<=" -> if (a <= b) 1 else 0
    ">" -> if (a > b) 1 else 0; else -> if (a >= b) 1 else 0
}

// Constant folding and propagation inside each block. Returns how many things it changed.
fun foldConstants(fn: IrFun): Int {
    var changes = 0
    for (b in fn.blocks) {
        val known = HashMap<String, Int>()
        fun sub(o: Opnd): Opnd = if (o is Vr && o.name in known) K(known.getValue(o.name)).also { changes++ } else o
        b.ins.replaceAll { i ->
            val j = when (i) {
                is Copy -> Copy(i.dst, sub(i.src))
                is BinI -> {
                    val a = sub(i.a); val c = sub(i.b)
                    val v = if (a is K && c is K) eval(i.op, a.value, c.value) else null
                    if (v != null) Copy(i.dst, K(v)).also { changes++ } else BinI(i.dst, i.op, a, c)
                }
                is UnI -> when (val a = sub(i.a)) {
                    is K -> Copy(i.dst, K(if (i.op == "-") -a.value else 1 - a.value)).also { changes++ }
                    else -> UnI(i.dst, i.op, a)
                }
                is CallI -> CallI(i.dst, i.fn, i.args.map(::sub))
                is PrintI -> PrintI(sub(i.a), i.bool)
            }
            def(j)?.let { d -> if (j is Copy && j.src is K) known[d] = j.src.value else known.remove(d) }
            j
        }
        b.term = when (val t = b.term) {
            is Branch -> when (val c = sub(t.cond)) {
                is K -> Jump(if (c.value != 0) t.t else t.f).also { changes++ }   // a constant condition picks one edge
                else -> Branch(c, t.t, t.f)
            }
            is Ret -> Ret(sub(t.value))
            else -> t
        }
    }
    return changes
}

fun removeUnreachable(fn: IrFun): Int {
    val seen = LinkedHashSet<String>()
    val work = ArrayDeque(listOf("entry"))
    while (work.isNotEmpty()) { val l = work.removeLast(); if (seen.add(l)) work += fn.succ(fn.block(l)) }
    val before = fn.blocks.size
    fn.blocks.removeAll { it.label !in seen }
    return before - fn.blocks.size
}

// A block whose only predecessor jumps straight to it can be glued onto that predecessor.
fun mergeBlocks(fn: IrFun): Int {
    var merged = 0
    while (true) {
        val preds = fn.blocks.flatMap { b -> fn.succ(b).map { it to b } }.groupBy({ it.first }, { it.second })
        val b = fn.blocks.firstOrNull { b ->
            val t = b.term
            t is Jump && t.to != "entry" && t.to != b.label && preds[t.to]?.size == 1
        } ?: return merged
        val c = fn.block((b.term as Jump).to)
        b.ins += c.ins; b.term = c.term
        fn.blocks.remove(c)
        merged++
    }
}

// Liveness: a backward dataflow analysis, iterated until nothing changes.
//   liveOut(B) = union of liveIn(S) over successors S;   liveIn(B) = uses(B) + (liveOut(B) - defs(B))
class Liveness(val liveIn: Map<String, Set<String>>, val liveOut: Map<String, Set<String>>, val rounds: Int)

fun liveness(fn: IrFun): Liveness {
    val liveIn = fn.blocks.associate { it.label to mutableSetOf<String>() }
    val liveOut = fn.blocks.associate { it.label to mutableSetOf<String>() }
    var rounds = 0
    do {
        rounds++
        var changed = false
        for (b in fn.blocks.asReversed()) {
            val out = fn.succ(b).flatMap { liveIn.getValue(it) }.toMutableSet()
            val live = HashSet(out)
            uses(b.term).filterIsInstance<Vr>().forEach { live += it.name }
            for (i in b.ins.asReversed()) {                           // walk the block backwards
                def(i)?.let { live -= it }
                uses(i).filterIsInstance<Vr>().forEach { live += it.name }
            }
            if (out != liveOut[b.label] || live != liveIn[b.label]) changed = true
            liveOut.getValue(b.label).apply { clear(); addAll(out) }
            liveIn.getValue(b.label).apply { clear(); addAll(live) }
        }
    } while (changed)
    return Liveness(liveIn, liveOut, rounds)
}

fun hasSideEffect(i: Ins) = i is CallI || i is PrintI ||
    (i is BinI && (i.op == "/" || i.op == "%") && (i.b !is K || i.b.value == 0))   // may throw

// Dead code elimination: drop an instruction whose result is never read, unless it does something else too.
fun eliminateDeadCode(fn: IrFun): Int {
    var removed = 0
    while (true) {
        val lv = liveness(fn)
        var changed = 0
        for (b in fn.blocks) {
            val live = HashSet(lv.liveOut.getValue(b.label))
            uses(b.term).filterIsInstance<Vr>().forEach { live += it.name }
            val keep = ArrayDeque<Ins>()
            for (i in b.ins.asReversed()) {
                val d = def(i)
                if (d != null && d !in live && !hasSideEffect(i)) { changed++; continue }
                d?.let { live -= it }
                uses(i).filterIsInstance<Vr>().forEach { live += it.name }
                keep.addFirst(i)
            }
            b.ins.clear(); b.ins.addAll(keep)
        }
        if (changed == 0) return removed
        removed += changed
    }
}

fun optimise(fn: IrFun): String {
    val before = fn.size()
    var folded = 0; var unreachable = 0; var merged = 0
    do {
        val f = foldConstants(fn); val u = removeUnreachable(fn); val m = mergeBlocks(fn)
        folded += f; unreachable += u; merged += m
    } while (f + u + m > 0)
    val dead = eliminateDeadCode(fn)
    return "${fn.name}: $before -> ${fn.size()} lines ($folded constants folded or propagated, $unreachable unreachable blocks, $merged merges, $dead dead instructions)"
}

fun lowerAll(src: String): List<IrFun> {
    val funs = parse(src)
    val checker = Checker(funs)
    val errors = checker.check()
    if (errors.isNotEmpty()) throw CompileError(errors.joinToString("\n"))
    return funs.map { Lower(it, checker.types).lower() }
}
