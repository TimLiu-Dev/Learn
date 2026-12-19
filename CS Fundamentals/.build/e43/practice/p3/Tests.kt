import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.ln

class SoftmaxTest {
    @Test fun `softmax gives probabilities in logit order`() {
        assertArrayEquals(doubleArrayOf(0.09003057, 0.24472847, 0.66524096), softmax(doubleArrayOf(1.0, 2.0, 3.0)), 1e-8)
    }

    @Test fun `huge logits do not overflow`() {
        assertArrayEquals("softmax([1000, 1000])", doubleArrayOf(0.5, 0.5), softmax(doubleArrayOf(1000.0, 1000.0)), 1e-12)
        assertEquals("loss with a confident right answer", 0.0, crossEntropy(doubleArrayOf(1000.0, 0.0), 0), 1e-12)
    }

    @Test fun `equal logits cost ln of the vocabulary size`() {
        assertEquals(ln(4.0), crossEntropy(DoubleArray(4), 2), 1e-12)
    }

    @Test fun `the gradient is p minus one-hot`() {
        val z = doubleArrayOf(0.5, -1.0, 2.0, 0.0)
        val g = gradient(z, 1)
        assertEquals("the gradient sums to zero", 0.0, g.sum(), 1e-12)
        val h = 1e-6
        for (i in z.indices) {
            val up = z.copyOf().also { it[i] += h }; val down = z.copyOf().also { it[i] -= h }
            assertEquals("dLoss/dz[$i]", (crossEntropy(up, 1) - crossEntropy(down, 1)) / (2 * h), g[i], 1e-7)
        }
    }
}
