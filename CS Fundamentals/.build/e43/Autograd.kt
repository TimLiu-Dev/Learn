import java.util.Locale

// A scalar that remembers how it was computed, so it can send gradients back to its inputs.
class Value(val data: Double, private val parents: List<Value> = emptyList()) {
    var grad = 0.0
    private var backwardStep: () -> Unit = {}

    operator fun plus(o: Value): Value {
        val out = Value(data + o.data, listOf(this, o))
        out.backwardStep = { grad += out.grad; o.grad += out.grad }           // d(a+b)/da = 1
        return out
    }

    operator fun times(o: Value): Value {
        val out = Value(data * o.data, listOf(this, o))
        out.backwardStep = { grad += o.data * out.grad; o.grad += data * out.grad }   // d(ab)/da = b
        return out
    }

    fun tanh(): Value {
        val t = kotlin.math.tanh(data)
        val out = Value(t, listOf(this))
        out.backwardStep = { grad += (1 - t * t) * out.grad }                  // d tanh(a)/da = 1 - tanh²
        return out
    }

    // Reverse mode: order the graph so every node comes after its inputs, then walk it backwards once.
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

fun f(x: Double) = String.format(Locale.ROOT, "%.6f", x)

// one neuron: tanh(w1*x1 + w2*x2 + b)
fun neuron(p: List<Value>) = (p[0] * p[1] + p[2] * p[3] + p[4]).tanh()

fun main() {
    val names = listOf("x1", "w1", "x2", "w2", "b")
    val start = doubleArrayOf(2.0, 0.5, -1.0, 0.5, 0.25)
    val p = start.map { Value(it) }
    val out = neuron(p)
    out.backward()
    println("output ${f(out.data)}")
    println("input  autograd   numeric")
    for (i in names.indices) {
        val h = 1e-6
        val up = neuron(start.mapIndexed { j, v -> Value(if (j == i) v + h else v) }).data
        val down = neuron(start.mapIndexed { j, v -> Value(if (j == i) v - h else v) }).data
        println(String.format(Locale.ROOT, "%-5s %9s %9s", names[i], f(p[i].grad), f((up - down) / (2 * h))))
    }

    // a value used twice: y = x*x + x, so dy/dx = 2x + 1 = 7 at x = 3
    val x = Value(3.0)
    val y = x * x + x
    y.backward()
    println("x used three times, dy/dx = ${x.grad}")

    // a training loop: fit tanh(w*x + b) to four points by gradient descent
    val xs = doubleArrayOf(-2.0, -1.0, 1.0, 2.0)
    val ys = doubleArrayOf(-0.9, -0.6, 0.2, 0.7)
    var w = 0.1; var b = 0.0
    for (step in 0..100) {
        val wv = Value(w); val bv = Value(b)
        var loss = Value(0.0)
        for (i in xs.indices) {
            val err = (wv * Value(xs[i]) + bv).tanh() + Value(-ys[i])
            loss += err * err
        }
        loss.backward()
        if (step % 25 == 0) println("step %3d  loss %s  w %s  b %s".format(Locale.ROOT, step, f(loss.data), f(w), f(b)))
        w -= 0.05 * wv.grad; b -= 0.05 * bv.grad
    }
}
