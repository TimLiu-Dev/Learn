class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    fun abs2() = re * re + im * im
    override fun toString() = "$re+${im}i"
}

// The mistake: updating in place, so the second line reads the already-changed a[i].
fun applyGate(state: Array<C>, g: Array<C>, k: Int): Array<C> {
    val a = state.copyOf()
    val bit = 1 shl k
    for (i in a.indices) if (i and bit == 0) {
        a[i] = g[0] * a[i] + g[1] * a[i or bit]
        a[i or bit] = g[2] * a[i] + g[3] * a[i or bit]
    }
    return a
}

fun probabilities(state: Array<C>) = DoubleArray(state.size) { state[it].abs2() }
