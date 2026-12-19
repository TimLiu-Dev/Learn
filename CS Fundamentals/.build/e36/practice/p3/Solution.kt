data class Op(val name: String, val pops: Int, val pushes: Int, val jump: Int? = null, val falls: Boolean = true)

fun maxStack(code: List<Op>): Int {
    val height = arrayOfNulls<Int>(code.size)                     // stack height on entry, once known
    val work = ArrayDeque<Int>()
    fun reach(i: Int, h: Int) {
        val seen = height[i]
        if (seen == null) { height[i] = h; work.add(i) }
        else check(seen == h) { "inconsistent stack height at $i: $seen vs $h" }
    }
    reach(0, 0)
    var max = 0
    while (work.isNotEmpty()) {
        val i = work.removeFirst()
        val op = code[i]
        val before = height[i]!!
        check(before >= op.pops) { "stack underflow at $i (${op.name})" }
        val after = before - op.pops + op.pushes
        max = maxOf(max, after)
        op.jump?.let { reach(it, after) }
        if (op.falls && i + 1 < code.size) reach(i + 1, after)
    }
    return max
}
