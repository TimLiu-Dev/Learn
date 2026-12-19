data class Op(val name: String, val pops: Int, val pushes: Int, val jump: Int? = null, val falls: Boolean = true)

fun maxStack(code: List<Op>): Int {
    var h = 0
    var max = 0
    for ((i, op) in code.withIndex()) {                           // straight down the list, ignoring jumps
        check(h >= op.pops) { "stack underflow at $i (${op.name})" }
        h = h - op.pops + op.pushes
        max = maxOf(max, h)
    }
    return max
}
