// Three fuzzers against L54's Calc (parse, then interpret): random text, blind mutation of seeds,
// and mutation guided by feedback. Then the crash it finds is minimised by delta debugging.
import java.util.Random
import java.util.concurrent.Executors

// Run every input on one worker thread with a small stack, so deep recursion fails on small inputs.
val worker = Executors.newSingleThreadExecutor { r -> Thread(null, r, "target", 256 * 1024L).apply { isDaemon = true } }

class Outcome(val kind: String, val reached: Int)      // reached: how much of the input the parser got through

// The fuzz target. A CalcError is Calc rejecting bad input politely; anything else is a crash.
fun runTarget(src: String): Outcome = worker.submit<Outcome> {
    try { interpret(parse(src)); Outcome("ok", src.length) }
    catch (e: CalcError) {
        val msg = e.message!!
        val kind = "error: " + msg.substringBefore(" at ").replace(Regex("'[^']*'"), "'?'")
        val lexical = msg.startsWith("unexpected character") || msg.startsWith("number too large")
        val parseError = msg.startsWith("expected")
        Outcome(kind, if (lexical) 0 else if (parseError) offsetOf(src, msg.substringAfter(" at ").substringBefore(" ")) else src.length)
    }
    catch (e: Throwable) { Outcome("CRASH " + e.javaClass.simpleName, src.length) }
}.get()

fun offsetOf(src: String, lineCol: String): Int {                 // "2:7" -> index into src
    val (line, col) = lineCol.split(":").map { it.toInt() }
    var i = 0
    repeat(line - 1) { i = src.indexOf('\n', i) + 1 }
    return minOf(src.length, i + col - 1)
}

// Feedback we can see from outside the parser: the kind of result, and how deeply nested the
// part it got through was, in power-of-two buckets (like AFL's hit-count buckets). Real fuzzers
// get this from instrumentation instead. A new feature makes an input "interesting".
fun features(src: String, o: Outcome): Set<String> {
    var depth = 0; var max = 0; var run = 0
    for (c in src.substring(0, o.reached)) {
        if (c == '(') depth++ else if (c == ')') depth--
        run = if (c == '-') run + 1 else 0
        max = maxOf(max, depth, run)
    }
    return setOf(o.kind, "${o.kind} at depth bucket ${32 - Integer.numberOfLeadingZeros(max)}")
}

const val ALPHABET = "0123456789 xy+-*/%^()=;let"
const val MAX_LEN = 4000

fun mutate(s: String, corpus: List<String>, rnd: Random): String {
    val b = StringBuilder(s)
    fun pos() = rnd.nextInt(b.length + 1)
    fun ch() = ALPHABET[rnd.nextInt(ALPHABET.length)]
    when (rnd.nextInt(5)) {
        0 -> if (b.isNotEmpty()) b.setCharAt(rnd.nextInt(b.length), ch())          // replace
        1 -> b.insert(pos(), ch())                                                  // insert
        2 -> if (b.isNotEmpty()) b.deleteCharAt(rnd.nextInt(b.length))              // delete
        3 -> if (b.isNotEmpty()) {                                                  // duplicate a slice
            val from = rnd.nextInt(b.length); val to = minOf(b.length, from + 1 + rnd.nextInt(b.length - from))
            b.insert(pos(), b.substring(from, to))
        }
        else -> { val o = corpus[rnd.nextInt(corpus.size)]                          // splice two inputs
                  b.setLength(rnd.nextInt(b.length + 1)); b.append(o, rnd.nextInt(o.length + 1), o.length) }
    }
    return if (b.length > MAX_LEN) b.substring(0, MAX_LEN) else b.toString()
}

// Like AFL's havoc stage: stack 1, 2, 4 or 8 random mutations on one input.
fun havoc(s: String, corpus: List<String>, rnd: Random): String {
    var out = s
    repeat(1 shl rnd.nextInt(4)) { out = mutate(out, corpus, rnd) }
    return out
}

class Report(val name: String) {
    var runs = 0; var ok = 0; val outcomes = HashSet<String>(); var crash: String? = null; var crashAt = 0
    fun add(input: String, outcome: String) {
        runs++; if (outcome == "ok") ok++; outcomes += outcome
        if (outcome.startsWith("CRASH") && crash == null) { crash = input; crashAt = runs }
    }
    override fun toString() = "%-18s ran ok %5d   kinds of result %2d   %s".format(name, ok, outcomes.size,
        crash?.let { "${outcomes.first { o -> o.startsWith("CRASH") }} at input $crashAt (${it.length} chars)" } ?: "no crash")
}

val SEEDS = listOf("let x = 3; x * (x + 1)", "1 + 2 * 3", "8 - 3 - 2", "2 ^ 3 ^ 2", "-2 ^ 2", "(7 % 4) / 2")

fun fuzz(name: String, budget: Int, seed: Long, next: (Random, MutableList<String>) -> String, guided: Boolean): Report {
    val rnd = Random(seed); val corpus = SEEDS.toMutableList(); val seen = HashSet<String>(); val r = Report(name)
    SEEDS.forEach { seen += features(it, runTarget(it)) }
    repeat(budget) {
        val input = next(rnd, corpus)
        val outcome = runTarget(input)
        r.add(input, outcome.kind)
        if (r.crash != null) return r
        if (guided && seen.addAll(features(input, outcome))) corpus += input      // keep what found something new
    }
    return r
}

// Delta debugging (Zeller & Hildebrandt): remove chunks, halving the chunk size, while the input still fails.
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
    val budget = 20_000
    println(fuzz("random text", budget, 1, { rnd, _ ->
        String(CharArray(1 + rnd.nextInt(20)) { (32 + rnd.nextInt(95)).toChar() }) }, guided = false))
    println(fuzz("blind mutation", budget, 1, { rnd, c -> havoc(c[rnd.nextInt(c.size)], c, rnd) }, guided = false))
    val g = fuzz("guided mutation", budget, 1, { rnd, c -> havoc(c[rnd.nextInt(c.size)], c, rnd) }, guided = true)
    println(g)

    val crash = g.crash ?: return
    val (small, tests) = ddmin(crash) { runTarget(it).kind.startsWith("CRASH") }
    println("minimised in $tests runs: ${crash.length} -> ${small.length} chars: ${runs(small)}")
    // The regression tests to keep: deep nesting must be rejected politely, never crash.
    for (deep in listOf("-".repeat(100_000) + "1", "(".repeat(100_000) + "1" + ")".repeat(100_000)))
        println("regression ${runs(deep.take(3))}... (${deep.length} chars): ${runTarget(deep).kind}")
    worker.shutdown()
}

// "aaab" -> "'a' x3 'b'": run-length, for printing long inputs
fun runs(s: String) = Regex("(.)\\1*").findAll(s).joinToString(" ") { "'${it.value[0]}'" + if (it.value.length > 1) " x${it.value.length}" else "" }
