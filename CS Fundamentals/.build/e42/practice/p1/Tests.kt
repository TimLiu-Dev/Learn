import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt

class GateTest {
    private val o = C(0.0, 0.0); private val l = C(1.0, 0.0); private val r = C(1 / sqrt(2.0), 0.0)
    private val X = arrayOf(o, l, l, o)
    private val H = arrayOf(r, r, r, C(-1 / sqrt(2.0), 0.0))
    private val S = arrayOf(l, o, o, C(0.0, 1.0))
    private fun zero(n: Int) = Array(1 shl n) { if (it == 0) l else o }
    private fun same(msg: String, re: Double, im: Double, c: C) { assertEquals("$msg (real part)", re, c.re, 1e-12); assertEquals("$msg (imaginary part)", im, c.im, 1e-12) }

    @Test fun `complex multiplication`() {
        same("(1+2i)(3-i)", 5.0, 5.0, C(1.0, 2.0) * C(3.0, -1.0))
        same("i times i", -1.0, 0.0, C(0.0, 1.0) * C(0.0, 1.0))
    }

    @Test fun `X on qubit 1 turns 00 into 10`() {
        assertArrayEquals("probabilities of |00>, |01>, |10>, |11>", doubleArrayOf(0.0, 0.0, 1.0, 0.0), probabilities(applyGate(zero(2), X, 1)), 1e-12)
    }

    @Test fun `H on both qubits gives every outcome a quarter`() {
        assertArrayEquals(doubleArrayOf(0.25, 0.25, 0.25, 0.25), probabilities(applyGate(applyGate(zero(2), H, 0), H, 1)), 1e-12)
    }

    @Test fun `H twice interferes back to 0`() {
        assertArrayEquals("HH|0>", doubleArrayOf(1.0, 0.0), probabilities(applyGate(applyGate(zero(1), H, 0), H, 0)), 1e-12)
    }

    @Test fun `S puts the phase i on the 1 part`() {
        val s = applyGate(applyGate(zero(1), H, 0), S, 0)
        same("amplitude of |0>", 1 / sqrt(2.0), 0.0, s[0]); same("amplitude of |1>", 0.0, 1 / sqrt(2.0), s[1])
    }

    @Test fun `the input state is not changed`() {
        val start = zero(1)
        applyGate(start, X, 0)
        same("start[0] after applyGate", 1.0, 0.0, start[0])
    }
}
