class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    fun abs2() = re * re + im * im
    override fun toString() = "$re+${im}i"
}

// g = g00, g01, g10, g11. Qubit k is bit k of the index.
fun applyGate(state: Array<C>, g: Array<C>, k: Int): Array<C> {
    val out = state.copyOf()
    val bit = 1 shl k
    for (i in state.indices) if (i and bit == 0) {
        val x = state[i]; val y = state[i or bit]           // read both before writing either
        out[i] = g[0] * x + g[1] * y
        out[i or bit] = g[2] * x + g[3] * y
    }
    return out
}

fun probabilities(state: Array<C>) = DoubleArray(state.size) { state[it].abs2() }
