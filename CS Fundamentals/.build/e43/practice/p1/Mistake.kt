// Overwrites gradients with = instead of adding: fine until a value is used twice.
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
        out.backwardStep = { grad = o.data * out.grad; o.grad = data * out.grad }   // overwrites instead of adding
        return out
    }

    fun tanh(): Value {
        val t = kotlin.math.tanh(data)
        val out = Value(t, listOf(this))
        out.backwardStep = { grad += (1 - t * t) * out.grad }   // tanh' = 1 - tanh², reusing the output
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

