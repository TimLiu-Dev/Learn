import java.util.Locale
import java.util.Random
import kotlin.math.exp

// ---- The data: 500 generated messages, about 20% spam (copy this part as given) ----
val SPAM = listOf("free", "win", "prize", "cash", "click", "offer", "urgent", "winner", "claim", "credit")
val HAM = listOf("meeting", "lunch", "tomorrow", "thanks", "report", "call", "home", "later", "project", "dinner")
val COMMON = listOf("you", "the", "now", "today", "please", "your", "a", "to", "for", "is")

class Message(val text: String, val spam: Boolean)

fun generate(count: Int, seed: Long): List<Message> {
    val rnd = Random(seed)
    return List(count) {
        val spam = rnd.nextDouble() < 0.2
        val words = List(5 + rnd.nextInt(5)) {
            val r = rnd.nextDouble()
            val pool = if (spam) {
                if (r < 0.45) SPAM else if (r < 0.60) HAM else COMMON
            } else {
                if (r < 0.08) SPAM else if (r < 0.58) HAM else COMMON
            }
            pool[rnd.nextInt(pool.size)]
        }
        Message(words.joinToString(" "), spam)
    }
}
// ---- end of the given part ----

val VOCAB = SPAM + HAM + COMMON

// Bag of words: feature j is 1.0 if vocabulary word j appears in the message.
fun featurize(text: String): DoubleArray {
    val words = text.split(" ").toSet()
    return DoubleArray(VOCAB.size) { if (VOCAB[it] in words) 1.0 else 0.0 }
}

class Model(val w: DoubleArray, var b: Double) {
    fun prob(x: DoubleArray): Double {
        var z = b
        for (j in w.indices) z += w[j] * x[j]
        return 1 / (1 + exp(-z))
    }
}

// Logistic regression by batch gradient descent on log loss + lambda * sum(w^2).
fun train(xs: List<DoubleArray>, ys: List<Boolean>, lambda: Double): Model {
    val m = Model(DoubleArray(VOCAB.size), 0.0)
    repeat(500) {
        val g = DoubleArray(VOCAB.size)
        var gb = 0.0
        for (i in xs.indices) {
            val err = m.prob(xs[i]) - (if (ys[i]) 1.0 else 0.0)
            for (j in g.indices) g[j] += err * xs[i][j] / xs.size
            gb += err / xs.size
        }
        for (j in g.indices) m.w[j] -= 0.5 * (g[j] + 2 * lambda * m.w[j])
        m.b -= 0.5 * gb
    }
    return m
}

// Confusion counts [tp, fp, fn, tn] at a threshold.
fun confusion(m: Model, xs: List<DoubleArray>, ys: List<Boolean>, threshold: Double): IntArray {
    val c = IntArray(4)
    for (i in xs.indices) {
        val predicted = m.prob(xs[i]) >= threshold
        c[if (predicted) (if (ys[i]) 0 else 1) else (if (ys[i]) 2 else 3)]++
    }
    return c
}

fun f1(c: IntArray): Double = if (c[0] == 0) 0.0 else 2.0 * c[0] / (2 * c[0] + c[1] + c[2])

fun main() {
    val data = generate(500, 2026)
    val xs = data.map { featurize(it.text) }
    val ys = data.map { it.spam }
    // The generator's order is already random: split 300 / 100 / 100.
    val (trX, trY) = xs.subList(0, 300) to ys.subList(0, 300)
    val (vaX, vaY) = xs.subList(300, 400) to ys.subList(300, 400)
    val (teX, teY) = xs.subList(400, 500) to ys.subList(400, 500)
    println("spam: train ${trY.count { it }}/300, valid ${vaY.count { it }}/100, test ${teY.count { it }}/100")

    // Choose lambda and threshold on the validation set only.
    var best = Triple(-1.0, 0.0, 0.0)            // (F1, lambda, threshold)
    for (lambda in listOf(0.0, 0.001, 0.01, 0.1)) {
        val m = train(trX, trY, lambda)
        for (t in listOf(0.3, 0.5, 0.7)) {
            val score = f1(confusion(m, vaX, vaY, t))
            println(String.format(Locale.ROOT, "lambda=%-5s threshold=%.1f  valid F1=%.3f", lambda.toString(), t, score))
            if (score > best.first) best = Triple(score, lambda, t)
        }
    }
    val (_, lambda, t) = best
    println("chosen: lambda=$lambda threshold=$t")

    // Touch the test set once.
    val model = train(trX, trY, lambda)
    val (tp, fp, fn, tn) = confusion(model, teX, teY, t).toList()
    println("test confusion matrix      predicted spam  predicted ham")
    println(String.format(Locale.ROOT, "  actually spam            %3d             %3d", tp, fn))
    println(String.format(Locale.ROOT, "  actually ham             %3d             %3d", fp, tn))
    println(String.format(Locale.ROOT, "test precision %.3f  recall %.3f  F1 %.3f  accuracy %.3f",
        tp.toDouble() / (tp + fp), tp.toDouble() / (tp + fn), f1(intArrayOf(tp, fp, fn, tn)), (tp + tn) / 100.0))

    val ranked = VOCAB.indices.sortedBy { model.w[it] }
    println("most spammy: " + ranked.takeLast(3).reversed().joinToString { String.format(Locale.ROOT, "%s %.2f", VOCAB[it], model.w[it]) })
    println("most hammy:  " + ranked.take(3).joinToString { String.format(Locale.ROOT, "%s %.2f", VOCAB[it], model.w[it]) })
    for (text in listOf("claim your free prize now", "thanks for lunch today", "urgent call about the project")) {
        println(String.format(Locale.ROOT, "%-30s P(spam)=%.3f", text, model.prob(featurize(text))))
    }
}
