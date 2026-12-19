// Branch predictors, measured on branch traces recorded from real loops: (branch address, taken?).
interface Predictor { val name: String; fun predict(pc: Int): Boolean; fun update(pc: Int, taken: Boolean) }

class AlwaysTaken : Predictor {
    override val name = "always taken"
    override fun predict(pc: Int) = true
    override fun update(pc: Int, taken: Boolean) {}
}

class OneBit(bits: Int = 10) : Predictor {                // remembers the last outcome per branch
    override val name = "1-bit"
    private val last = BooleanArray(1 shl bits) { true }
    private val mask = (1 shl bits) - 1
    override fun predict(pc: Int) = last[pc and mask]
    override fun update(pc: Int, taken: Boolean) { last[pc and mask] = taken }
}

class TwoBit(bits: Int = 10) : Predictor {                // saturating counters 0..3; 2 and 3 predict taken
    override val name = "2-bit"
    private val counters = IntArray(1 shl bits) { 2 }
    private val mask = (1 shl bits) - 1
    override fun predict(pc: Int) = counters[pc and mask] >= 2
    override fun update(pc: Int, taken: Boolean) {
        val i = pc and mask
        counters[i] = if (taken) minOf(3, counters[i] + 1) else maxOf(0, counters[i] - 1)
    }
}

class Gshare(private val bits: Int = 10) : Predictor {    // 2-bit counters indexed by pc XOR global history
    override val name = "gshare"
    private val counters = IntArray(1 shl bits) { 2 }
    private val mask = (1 shl bits) - 1
    private var history = 0                                // the last `bits` outcomes of all branches
    private fun index(pc: Int) = (pc xor history) and mask
    override fun predict(pc: Int) = counters[index(pc)] >= 2
    override fun update(pc: Int, taken: Boolean) {
        val i = index(pc)
        counters[i] = if (taken) minOf(3, counters[i] + 1) else maxOf(0, counters[i] - 1)
        history = ((history shl 1) or (if (taken) 1 else 0)) and mask
    }
}

// Trace recording: each `if` or loop test in the instrumented code calls branch(pc, condition).
class Trace { val events = mutableListOf<Pair<Int, Boolean>>(); fun branch(pc: Int, c: Boolean) = c.also { events += pc to c } }

fun innerLoop() = Trace().apply { for (i in 0 until 2000) { var j = 0; while (branch(1, j < 4)) j++ } }
fun dataBranch(sorted: Boolean) = Trace().apply {
    val rnd = java.util.Random(42)                         // java.util.Random: the same data as Java
    val data = IntArray(10_000) { rnd.nextInt(256) }.also { if (sorted) it.sort() }
    var sum = 0
    for (x in data) if (branch(2, x >= 128)) sum += x       // L52's sorted-vs-unsorted branch
}
fun alternating() = Trace().apply { for (i in 0 until 10_000) branch(3, i % 2 == 0) }

fun accuracy(p: Predictor, t: Trace): Double {
    var right = 0
    for ((pc, taken) in t.events) { if (p.predict(pc) == taken) right++; p.update(pc, taken) }
    return 100.0 * right / t.events.size
}

fun main() {
    val traces = linkedMapOf("loop of 4, 2000 times" to innerLoop(), "x >= 128, random data" to dataBranch(false),
        "x >= 128, sorted data" to dataBranch(true), "taken every other time" to alternating())
    val makers = listOf(::AlwaysTaken, { OneBit() }, { TwoBit() }, { Gshare() })
    println("prediction accuracy %")
    println("%-26s".format("trace") + makers.joinToString("") { "%14s".format(it().name) })
    for ((name, t) in traces)
        println("%-26s".format(name) + makers.joinToString("") { "%14.1f".format(accuracy(it(), t)) })
}
