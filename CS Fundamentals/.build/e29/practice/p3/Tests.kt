import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Random

class NeuronGradTest {
    @Test fun `numeric gradient of x squared y plus 3y at (2, 1) is (4, 7)`() {
        val g = numericGradient({ p -> p[0] * p[0] * p[1] + 3 * p[1] }, doubleArrayOf(2.0, 1.0))
        assertArrayEquals(doubleArrayOf(4.0, 7.0), g, 1e-6)
    }

    @Test fun `numeric gradient leaves its input alone`() {
        val p = doubleArrayOf(2.0, 1.0)
        numericGradient({ q -> q[0] * q[1] }, p)
        assertArrayEquals(doubleArrayOf(2.0, 1.0), p, 0.0)
    }

    @Test fun `the bias gradient is dL by dz`() {
        // w·x + b = 0, so a = 0.5: dL/dz = 2(0.5 - 1) * 0.5 * 0.5 = -0.25
        val g = neuronGrad(doubleArrayOf(1.0, -1.0), 0.0, doubleArrayOf(2.0, 2.0), 1.0)
        assertEquals("dL/db", -0.25, g[2], 1e-12)
        assertArrayEquals("dL/dw = dL/dz * x", doubleArrayOf(-0.5, -0.5), g.copyOf(2), 1e-12)
    }

    @Test fun `chain rule matches the numeric gradient on random neurons`() {
        val rnd = Random(7)
        repeat(20) { trial ->
            val n = 1 + rnd.nextInt(4)
            val w = DoubleArray(n) { rnd.nextGaussian() }
            val x = DoubleArray(n) { rnd.nextGaussian() }
            val b = rnd.nextGaussian()
            val y = if (rnd.nextBoolean()) 1.0 else 0.0
            // pack (w, b) into one vector so numericGradient can nudge the bias too
            val loss = { p: DoubleArray -> val a = sigmoid(dot(p.copyOf(n), x) + p[n]); (a - y) * (a - y) }
            val numeric = numericGradient(loss, w + b)
            assertArrayEquals("trial $trial", numeric, neuronGrad(w, b, x, y), 1e-6)
        }
    }
}
