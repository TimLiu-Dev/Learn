// A classic 5-stage in-order pipeline (IF ID EX MEM WB), one instruction per cycle, timed by rules.
data class Instr(val text: String, val dest: String?, val srcs: List<String>, val load: Boolean = false, val taken: Boolean = false)

fun schedule(prog: List<Instr>, forwarding: Boolean): List<Triple<Int, Int, Int>> {   // (IF, ID, EX) cycles
    val ex = IntArray(prog.size); val id = IntArray(prog.size); val fetch = IntArray(prog.size)
    for ((i, ins) in prog.withIndex()) {
        val redirect = if (i > 0 && prog[i - 1].taken) ex[i - 1] + 1 else 0     // taken branch resolves in EX
        fetch[i] = maxOf(if (i == 0) 1 else id[i - 1], redirect)               // IF waits while ID is busy
        id[i] = maxOf(fetch[i] + 1, if (i == 0) 0 else ex[i - 1])              // ID waits while EX is busy
        var e = id[i] + 1
        for (s in ins.srcs) {
            val p = (i - 1 downTo 0).firstOrNull { prog[it].dest == s } ?: continue   // latest writer of s
            e = maxOf(e, when {
                !forwarding -> ex[p] + 3                   // read the register file after WB (ex+2)
                prog[p].load -> ex[p] + 2                  // loaded value exists after MEM
                else -> ex[p] + 1                          // ALU result forwarded from EX
            })
        }
        ex[i] = e
    }
    return prog.indices.map { Triple(fetch[it], id[it], ex[it]) }
}

fun show(prog: List<Instr>, forwarding: Boolean) {
    val t = schedule(prog, forwarding)
    val last = t.last().third + 2
    println(if (forwarding) "with forwarding:" else "without forwarding:")
    println("%-18s".format("") + (1..last).joinToString("") { "%4d".format(it) })
    for ((i, ins) in prog.withIndex()) {
        val (f, d, e) = t[i]
        val row = (1..last).joinToString("") { c ->
            "%4s".format(when {
                c == f -> "IF"; c in f + 1 until d -> "s"           // stalled in IF
                c == d -> "ID"; c in d + 1 until e -> "s"           // stalled in ID
                c == e -> "EX"; c == e + 1 -> "MEM"; c == e + 2 -> "WB"; else -> ""
            })
        }
        println("%-18s".format(ins.text) + row)
    }
    println("${prog.size} instructions in $last cycles\n")
}

fun main() {
    val prog = listOf(
        Instr("lw  x1, 0(x10)", "x1", listOf("x10"), load = true),
        Instr("add x2, x1, x1", "x2", listOf("x1")),                 // load-use
        Instr("sub x3, x2, x4", "x3", listOf("x2", "x4")),           // ALU to ALU
        Instr("beq x3, x0, L", null, listOf("x3"), taken = true),    // taken: 2 wrong fetches flushed
        Instr("L: or x5, x3, x6", "x5", listOf("x3", "x6")),
    )
    show(prog, forwarding = false)
    show(prog, forwarding = true)
}
