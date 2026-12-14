import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetricsTest {
    @Test fun `the 1 percent disease test has low precision`() {
        val c = Confusion(tp = 90, fp = 495, fn = 10, tn = 9405)
        assertEquals("precision", 0.1538, c.precision, 1e-4)
        assertEquals("recall", 0.9, c.recall, 1e-4)
        assertEquals("f1", 0.2628, c.f1, 1e-4)
    }

    @Test fun `predicting nothing gives zeros, not NaN`() {
        val c = Confusion(tp = 0, fp = 0, fn = 100, tn = 9900)
        assertEquals("precision", 0.0, c.precision, 0.0)
        assertEquals("recall", 0.0, c.recall, 0.0)
        assertEquals("f1", 0.0, c.f1, 0.0)
    }

    @Test fun `a score equal to the threshold counts as positive`() {
        val c = confusion(doubleArrayOf(0.9, 0.5, 0.2, 0.7), booleanArrayOf(true, false, true, false), 0.5)
        assertEquals(Confusion(tp = 1, fp = 2, fn = 1, tn = 0), c)
    }

    @Test fun `raising the threshold never adds positive predictions`() {
        val scores = doubleArrayOf(0.95, 0.8, 0.65, 0.5, 0.35, 0.2, 0.05)
        val labels = booleanArrayOf(true, true, false, true, false, false, true)
        val predictedPositive = listOf(0.1, 0.3, 0.5, 0.7, 0.9).map { confusion(scores, labels, it).let { c -> c.tp + c.fp } }
        assertEquals(listOf(6, 5, 4, 2, 1), predictedPositive)
        assertTrue("recall at 0.1 should be 0.75", confusion(scores, labels, 0.1).recall == 0.75)
    }
}
