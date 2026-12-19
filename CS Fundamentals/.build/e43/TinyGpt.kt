import java.io.File
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

// ---------- one weight tensor, its gradient and Adam's two running averages ----------
class Param(n: Int) {
    val w = DoubleArray(n); val g = DoubleArray(n); val m = DoubleArray(n); val v = DoubleArray(n)
}

// ---------- a decoder-only transformer: pre-LayerNorm blocks of causal self-attention + ReLU MLP ----------
class Gpt(val V: Int, val T: Int, val C: Int, val H: Int, val L: Int, rnd: Random) {
    val F = 4 * C
    val params = mutableListOf<Param>()
    private fun param(n: Int, std: Double, rnd: Random) = Param(n).also { p ->
        for (i in 0 until n) p.w[i] = std * rnd.nextGaussian()
        params += p
    }
    private fun ones(n: Int) = Param(n).also { it.w.fill(1.0); params += it }

    val wte = param(V * C, 0.1, rnd); val wpe = param(T * C, 0.1, rnd)
    val ln1G = arrayOfNulls<Param>(L); val ln1B = arrayOfNulls<Param>(L)
    val wQkv = arrayOfNulls<Param>(L); val wO = arrayOfNulls<Param>(L)
    val ln2G = arrayOfNulls<Param>(L); val ln2B = arrayOfNulls<Param>(L)
    val w1 = arrayOfNulls<Param>(L); val w2 = arrayOfNulls<Param>(L)
    init {
        for (l in 0 until L) {
            ln1G[l] = ones(C); ln1B[l] = param(C, 0.0, rnd)
            wQkv[l] = param(C * 3 * C, 1 / sqrt(C.toDouble()), rnd)
            wO[l] = param(C * C, 1 / sqrt(C.toDouble()), rnd)
            ln2G[l] = ones(C); ln2B[l] = param(C, 0.0, rnd)
            w1[l] = param(C * F, sqrt(2.0 / C), rnd)                                // He init: a ReLU follows
            w2[l] = param(F * C, 1 / sqrt(F.toDouble()), rnd)
        }
    }
    val lnfG = ones(C); val lnfB = param(C, 0.0, rnd)
    val wOut = param(C * V, 1 / sqrt(C.toDouble()), rnd)

    // activations kept from the forward pass for the backward pass
    var B = 0; var Tn = 0; var N = 0
    lateinit var idx: IntArray; var tgt: IntArray? = null
    var xIn = arrayOf<DoubleArray>(); var ln1 = xIn; var mean1 = xIn; var rstd1 = xIn; var qkv = xIn; var att = xIn
    var atty = xIn; var x1 = xIn; var ln2 = xIn; var mean2 = xIn; var rstd2 = xIn; var hPre = xIn; var hAct = xIn
    var xF = DoubleArray(0); var lnf = xF; var meanF = xF; var rstdF = xF; var probs = xF

    // tokens: B rows of Tn ids; targets may be null (generation). Returns the mean cross-entropy, or 0.
    fun forward(tokens: IntArray, targets: IntArray?, B: Int, Tn: Int): Double {
        this.B = B; this.Tn = Tn; N = B * Tn; idx = tokens; tgt = targets
        fun blank() = Array(L) { DoubleArray(0) }
        xIn = Array(L + 1) { DoubleArray(0) }; ln1 = blank(); mean1 = blank(); rstd1 = blank(); qkv = blank(); att = blank()
        atty = blank(); x1 = blank(); ln2 = blank(); mean2 = blank(); rstd2 = blank(); hPre = blank(); hAct = blank()
        var x = DoubleArray(N * C)
        for (n in 0 until N)
            for (c in 0 until C) x[n * C + c] = wte.w[tokens[n] * C + c] + wpe.w[(n % Tn) * C + c]
        for (l in 0 until L) {
            xIn[l] = x
            mean1[l] = DoubleArray(N); rstd1[l] = DoubleArray(N)
            ln1[l] = layerNorm(x, ln1G[l]!!.w, ln1B[l]!!.w, mean1[l], rstd1[l])
            qkv[l] = matmul(ln1[l], wQkv[l]!!.w, C, 3 * C)
            att[l] = DoubleArray(B * H * Tn * Tn)
            atty[l] = attention(qkv[l], att[l])
            val proj = matmul(atty[l], wO[l]!!.w, C, C)
            x1[l] = DoubleArray(N * C) { x[it] + proj[it] }                          // residual
            mean2[l] = DoubleArray(N); rstd2[l] = DoubleArray(N)
            ln2[l] = layerNorm(x1[l], ln2G[l]!!.w, ln2B[l]!!.w, mean2[l], rstd2[l])
            hPre[l] = matmul(ln2[l], w1[l]!!.w, C, F)
            hAct[l] = DoubleArray(N * F) { maxOf(0.0, hPre[l][it]) }
            val mlp = matmul(hAct[l], w2[l]!!.w, F, C)
            x = DoubleArray(N * C) { x1[l][it] + mlp[it] }                           // residual
        }
        xF = x; meanF = DoubleArray(N); rstdF = DoubleArray(N)
        lnf = layerNorm(x, lnfG.w, lnfB.w, meanF, rstdF)
        probs = matmul(lnf, wOut.w, C, V)                                            // logits, softmaxed in place
        var loss = 0.0
        for (n in 0 until N) {
            val o = n * V
            var max = Double.NEGATIVE_INFINITY; var sum = 0.0
            for (j in 0 until V) max = maxOf(max, probs[o + j])
            for (j in 0 until V) { probs[o + j] = exp(probs[o + j] - max); sum += probs[o + j] }
            for (j in 0 until V) probs[o + j] /= sum
            if (targets != null) loss -= ln(probs[o + targets[n]])
        }
        return loss / N
    }

    fun backward() {
        for (p in params) p.g.fill(0.0)
        val t = tgt!!
        val dLogits = DoubleArray(N * V)
        for (n in 0 until N)                                                         // softmax + cross-entropy: (p - onehot) / N
            for (j in 0 until V) dLogits[n * V + j] = (probs[n * V + j] - (if (j == t[n]) 1 else 0)) / N
        val dLnf = matmulBack(dLogits, lnf, wOut, C, V)
        var dx = DoubleArray(N * C)
        layerNormBack(dLnf, xF, lnfG, lnfB, meanF, rstdF, dx)
        for (l in L - 1 downTo 0) {
            val dHAct = matmulBack(dx, hAct[l], w2[l]!!, F, C)                      // dx flows into the MLP branch...
            for (i in 0 until N * F) if (hPre[l][i] <= 0) dHAct[i] = 0.0
            val dLn2 = matmulBack(dHAct, ln2[l], w1[l]!!, C, F)
            val dx1 = dx.clone()                                                     // ...and straight through the residual
            layerNormBack(dLn2, x1[l], ln2G[l]!!, ln2B[l]!!, mean2[l], rstd2[l], dx1)
            val dAtty = matmulBack(dx1, atty[l], wO[l]!!, C, C)
            val dQkv = attentionBack(dAtty, qkv[l], att[l])
            val dLn1 = matmulBack(dQkv, ln1[l], wQkv[l]!!, C, 3 * C)
            dx = dx1.clone()
            layerNormBack(dLn1, xIn[l], ln1G[l]!!, ln1B[l]!!, mean1[l], rstd1[l], dx)
        }
        for (n in 0 until N)
            for (c in 0 until C) { wte.g[idx[n] * C + c] += dx[n * C + c]; wpe.g[(n % Tn) * C + c] += dx[n * C + c] }
    }

    // out[n][o] = sum_i x[n][i] * w[i][o]
    fun matmul(x: DoubleArray, w: DoubleArray, inn: Int, out: Int): DoubleArray {
        val y = DoubleArray(N * out)
        for (n in 0 until N)
            for (i in 0 until inn) {
                val xi = x[n * inn + i]
                for (o in 0 until out) y[n * out + o] += xi * w[i * out + o]
            }
        return y
    }

    // given dy, add dW = x^T dy into w.g and return dx = dy W^T
    fun matmulBack(dy: DoubleArray, x: DoubleArray, w: Param, inn: Int, out: Int): DoubleArray {
        val dx = DoubleArray(N * inn)
        for (n in 0 until N)
            for (i in 0 until inn) {
                var s = 0.0; val xi = x[n * inn + i]
                for (o in 0 until out) { s += dy[n * out + o] * w.w[i * out + o]; w.g[i * out + o] += xi * dy[n * out + o] }
                dx[n * inn + i] = s
            }
        return dx
    }

    fun layerNorm(x: DoubleArray, g: DoubleArray, b: DoubleArray, mean: DoubleArray, rstd: DoubleArray): DoubleArray {
        val y = DoubleArray(N * C)
        for (n in 0 until N) {
            var m = 0.0; var variance = 0.0
            for (c in 0 until C) m += x[n * C + c]
            m /= C
            for (c in 0 until C) { val d = x[n * C + c] - m; variance += d * d }
            val r = 1 / sqrt(variance / C + 1e-5)
            mean[n] = m; rstd[n] = r
            for (c in 0 until C) y[n * C + c] = (x[n * C + c] - m) * r * g[c] + b[c]
        }
        return y
    }

    // adds the gradient with respect to x into dx
    fun layerNormBack(dy: DoubleArray, x: DoubleArray, g: Param, b: Param, mean: DoubleArray, rstd: DoubleArray, dx: DoubleArray) {
        for (n in 0 until N) {
            var dMean = 0.0; var dDot = 0.0
            for (c in 0 until C) {
                val xhat = (x[n * C + c] - mean[n]) * rstd[n]; val dxhat = dy[n * C + c] * g.w[c]
                g.g[c] += dy[n * C + c] * xhat; b.g[c] += dy[n * C + c]
                dMean += dxhat; dDot += dxhat * xhat
            }
            dMean /= C; dDot /= C
            for (c in 0 until C) {
                val xhat = (x[n * C + c] - mean[n]) * rstd[n]
                dx[n * C + c] += rstd[n] * (dy[n * C + c] * g.w[c] - dMean - xhat * dDot)
            }
        }
    }

    // causal multi-head attention; qkv rows are [q | k | v], each C wide, head h uses columns h*hs .. h*hs+hs-1
    fun attention(qkv: DoubleArray, att: DoubleArray): DoubleArray {
        val hs = C / H; val c3 = 3 * C
        val scale = 1 / sqrt(hs.toDouble())
        val y = DoubleArray(N * C)
        for (b in 0 until B) for (h in 0 until H) for (t in 0 until Tn) {
            val q = (b * Tn + t) * c3 + h * hs; val a = ((b * H + h) * Tn + t) * Tn
            var max = Double.NEGATIVE_INFINITY; var sum = 0.0
            for (t2 in 0..t) {                                                       // the mask: only t2 <= t
                val k = (b * Tn + t2) * c3 + C + h * hs
                var s = 0.0
                for (i in 0 until hs) s += qkv[q + i] * qkv[k + i]
                att[a + t2] = s * scale
                max = maxOf(max, att[a + t2])
            }
            for (t2 in 0..t) { att[a + t2] = exp(att[a + t2] - max); sum += att[a + t2] }
            for (t2 in 0..t) {
                att[a + t2] /= sum
                val v = (b * Tn + t2) * c3 + 2 * C + h * hs; val o = (b * Tn + t) * C + h * hs
                for (i in 0 until hs) y[o + i] += att[a + t2] * qkv[v + i]
            }
        }
        return y
    }

    fun attentionBack(dy: DoubleArray, qkv: DoubleArray, att: DoubleArray): DoubleArray {
        val hs = C / H; val c3 = 3 * C
        val scale = 1 / sqrt(hs.toDouble())
        val dQkv = DoubleArray(N * c3); val dAtt = DoubleArray(Tn)
        for (b in 0 until B) for (h in 0 until H) for (t in 0 until Tn) {
            val q = (b * Tn + t) * c3 + h * hs; val a = ((b * H + h) * Tn + t) * Tn; val o = (b * Tn + t) * C + h * hs
            var dot = 0.0
            for (t2 in 0..t) {                                                       // through the weighted sum of values
                val v = (b * Tn + t2) * c3 + 2 * C + h * hs
                var s = 0.0
                for (i in 0 until hs) { s += dy[o + i] * qkv[v + i]; dQkv[v + i] += att[a + t2] * dy[o + i] }
                dAtt[t2] = s
                dot += att[a + t2] * s
            }
            for (t2 in 0..t) {                                                       // through the softmax, then q.k
                val dScore = att[a + t2] * (dAtt[t2] - dot) * scale
                val k = (b * Tn + t2) * c3 + C + h * hs
                for (i in 0 until hs) { dQkv[q + i] += dScore * qkv[k + i]; dQkv[k + i] += dScore * qkv[q + i] }
            }
        }
        return dQkv
    }

    // Adam (Kingma and Ba, Algorithm 1), step t counts from 1
    fun adam(lr: Double, t: Int) {
        val b1 = 0.9; val b2 = 0.999; val eps = 1e-8
        for (p in params)
            for (i in p.w.indices) {
                p.m[i] = b1 * p.m[i] + (1 - b1) * p.g[i]
                p.v[i] = b2 * p.v[i] + (1 - b2) * p.g[i] * p.g[i]
                val mHat = p.m[i] / (1 - b1.pow(t)); val vHat = p.v[i] / (1 - b2.pow(t))
                p.w[i] -= lr * mHat / (sqrt(vHat) + eps)
            }
    }

    fun count() = params.sumOf { it.w.size }
}

// ---------- data ----------
fun loadText(path: String): String {
    val raw = File(path).readText()
    val start = raw.indexOf('\n', raw.indexOf("*** START OF")) + 1
    val end = raw.indexOf("*** END OF")
    return raw.substring(start, end).trim().replace(Regex("\\s+"), " ")
}

var vocab = ""
fun encode(s: String) = IntArray(s.length) { vocab.indexOf(s[it]) }

// mean loss over every position of the text, cut into windows of T, in bits per character
fun bitsPerChar(m: Gpt, data: IntArray): Double {
    val T = m.T; val windows = (data.size - 1) / T
    var done = 0; var total = 0.0
    while (done < windows) {
        val b = minOf(16, windows - done)
        val x = IntArray(b * T); val y = IntArray(b * T)
        for (r in 0 until b) for (t in 0 until T) { x[r * T + t] = data[(done + r) * T + t]; y[r * T + t] = data[(done + r) * T + t + 1] }
        total += m.forward(x, y, b, T) * b * T
        done += b
    }
    return total / (windows * T) / ln(2.0)
}

fun fmt(s: String, vararg a: Any) = String.format(Locale.ROOT, s, *a)

// trainEval: a fixed slice of the training text, the same size as the test text, so both are cheap to score
fun train(m: Gpt, data: IntArray, trainEval: IntArray, v: IntArray, steps: Int, B: Int, lr: Double, rnd: Random, every: Int): Double {
    val T = m.T
    var recent = 0.0
    println(fmt("step %4d  train %.3f  val %.3f bits/char", 0, bitsPerChar(m, trainEval), bitsPerChar(m, v)))
    for (step in 1..steps) {
        val x = IntArray(B * T); val y = IntArray(B * T)
        for (r in 0 until B) {                                                       // a minibatch of random windows
            val s = rnd.nextInt(data.size - T)
            for (t in 0 until T) { x[r * T + t] = data[s + t]; y[r * T + t] = data[s + t + 1] }
        }
        recent += m.forward(x, y, B, T)
        m.backward()
        m.adam(lr, step)
        if (step % every == 0) {
            println(fmt("step %4d  train %.3f  val %.3f bits/char  (batch loss %.3f)",
                step, bitsPerChar(m, trainEval), bitsPerChar(m, v), recent / every / ln(2.0)))
            recent = 0.0
        }
    }
    return bitsPerChar(m, v)
}

fun sample(m: Gpt, prompt: String, n: Int, temp: Double, rnd: Random): String {
    val sb = StringBuilder(prompt)
    repeat(n) {
        val ctx = if (sb.length > m.T) sb.substring(sb.length - m.T) else sb.toString()
        m.forward(encode(ctx), null, 1, ctx.length)
        val o = (ctx.length - 1) * m.V
        val w = DoubleArray(m.V)                                                     // p^(1/T), renormalised = softmax(logits / T)
        var sum = 0.0
        for (j in 0 until m.V) { w[j] = m.probs[o + j].pow(1 / temp); sum += w[j] }
        var r = rnd.nextDouble() * sum
        var pick = m.V - 1
        for (j in 0 until m.V) { r -= w[j]; if (r < 0) { pick = j; break } }
        sb.append(vocab[pick])
    }
    return sb.toString()
}

// compare every analytic gradient with a centered finite difference, on a tiny random model
fun gradCheck() {
    val rnd = Random(7)
    val m = Gpt(5, 4, 8, 2, 2, rnd)
    val x = IntArray(2 * 4); val y = IntArray(2 * 4)
    for (i in x.indices) { x[i] = rnd.nextInt(5); y[i] = rnd.nextInt(5) }
    m.forward(x, y, 2, 4)
    m.backward()
    var worst = 0.0; val h = 1e-5
    for (p in m.params)
        for (i in p.w.indices) {
            val saved = p.w[i]
            p.w[i] = saved + h; val up = m.forward(x, y, 2, 4)
            p.w[i] = saved - h; val down = m.forward(x, y, 2, 4)
            p.w[i] = saved
            val num = (up - down) / (2 * h); val ana = p.g[i]
            val scale = maxOf(abs(num), abs(ana))
            if (scale > 1e-9) worst = maxOf(worst, abs(num - ana) / scale)
        }
    println(fmt("gradient check: %d parameters, worst relative error %.1e", m.count(), worst))
}

fun main() {
    gradCheck()
    val text = loadText("data/alice.txt")
    val split = (text.length * 0.9).toInt()
    val trainText = text.substring(0, split); val testText = text.substring(split)
    vocab = trainText.toSortedSet().joinToString("")
    val unseen = testText.count { vocab.indexOf(it) < 0 }
    println("text: ${trainText.length} train chars, ${testText.length} test chars, vocabulary ${vocab.length}, test chars not in it: $unseen")
    val train = encode(trainText); val test = encode(testText)

    val rnd = Random(42)
    val m = Gpt(vocab.length, 32, 48, 4, 2, rnd)
    println("model: 2 layers, 4 heads, width 48, context 32, ${m.count()} parameters")
    train(m, train, train.copyOf(test.size), test, 3000, 16, 3e-3, rnd, 250)
    for (temp in doubleArrayOf(0.5, 1.0))
        println(fmt("T = %.1f: %s", temp, sample(m, "Alice ", 200, temp, rnd)))

    // the same model trained on only 2,000 characters: watch the two curves part
    val tiny = train.copyOf(2000)
    val small = Gpt(vocab.length, 32, 48, 4, 2, Random(42))
    println("overfitting: the same model on the first 2,000 training characters only")
    train(small, tiny, tiny, test, 1000, 16, 3e-3, Random(1), 100)
}
