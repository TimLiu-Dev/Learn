// A scalar that remembers how it was computed, so it can send gradients back to its inputs.
class Value(val data: Double, private val parents: List<Value> = emptyList()) {
    var grad = 0.0
    private var backwardStep: () -> Unit = {}

    operator fun plus(o: Value): Value {
        val out = Value(data + o.data, listOf(this, o))
        out.backwardStep = { grad += out.grad; o.grad += out.grad }
        return out
    }

    operator fun times(o: Value): Value {
        val out = Value(data * o.data, listOf(this, o))
        out.backwardStep = { TODO("send o.data * out.grad to this, and data * out.grad to o") }
        return out
    }

    fun tanh(): Value {
        val t = kotlin.math.tanh(data)
        val out = Value(t, listOf(this))
        out.backwardStep = { TODO("send (1 - t * t) * out.grad to this") }
        return out
    }

    fun backward() {
        val order = mutableListOf<Value>()
        val seen = HashSet<Value>()
        fun visit(v: Value) {
            if (seen.add(v)) { v.parents.forEach(::visit); order += v }
        }
        visit(this)
        grad = 1.0
        for (v in order.asReversed()) v.backwardStep()
    }
}

