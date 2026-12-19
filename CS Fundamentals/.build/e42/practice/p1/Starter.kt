class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C): C = TODO("(ac - bd) + (ad + bc)i")
    fun abs2() = re * re + im * im
    override fun toString() = "$re+${im}i"
}

// g = g00, g01, g10, g11. Qubit k is bit k of the index.
fun applyGate(state: Array<C>, g: Array<C>, k: Int): Array<C> {
    TODO("for each pair of indices that differ only in bit k, multiply (a[i], a[j]) by g")
}

fun probabilities(state: Array<C>): DoubleArray {
    TODO("|amplitude|² for each basis state")
}
