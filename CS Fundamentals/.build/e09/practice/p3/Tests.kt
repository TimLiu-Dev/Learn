import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class ScalerTest {
    @Test fun `fit learns the mean and population standard deviation`() {
        val s = Scaler.fit(doubleArrayOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertEquals("mean", 5.0, s.mean, 1e-12)
        assertEquals("sd (divide by n, not n - 1)", 2.0, s.sd, 1e-12)
        assertEquals("transform(9.0)", 2.0, s.transform(9.0), 1e-12)
    }

    @Test fun `a constant feature scales to zero, not NaN`() {
        val s = Scaler.fit(doubleArrayOf(3.0, 3.0, 3.0))
        assertEquals(0.0, s.transform(3.0), 0.0)
        assertEquals(0.0, s.transform(10.0), 0.0)
    }

    @Test fun `scaled training data has mean 0`() {
        val (train, _) = scaleSplit(doubleArrayOf(1.0, 2.0, 3.0, 10.0), doubleArrayOf(500.0))
        assertEquals("mean of scaled train", 0.0, train.average(), 1e-12)
    }

    @Test fun `the test set is scaled with training statistics only`() {
        // train has mean 5 and sd 5, so 100 becomes (100 - 5) / 5 = 19
        val (_, test) = scaleSplit(doubleArrayOf(0.0, 10.0), doubleArrayOf(100.0, 5.0))
        assertArrayEquals(doubleArrayOf(19.0, 0.0), test, 1e-12)
    }
}
