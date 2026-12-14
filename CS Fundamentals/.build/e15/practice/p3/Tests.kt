import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class RotationTest {
    // DEKs 111, 222, 333; v1 and v2 are old KEKs, v3 is current
    fun ring() = KeyRing(mutableMapOf(1 to 0x5A5A, 2 to 0x1234, 3 to 0x7777))
    fun records(r: KeyRing) = listOf(
        Record("a", 1, wrap(r.keks.getValue(1), 111), "ct-a"),
        Record("b", 2, wrap(r.keks.getValue(2), 222), "ct-b"),
        Record("c", 3, wrap(r.keks.getValue(3), 333), "ct-c"))

    @Test fun `every record ends up on the current KEK with the same data key`() {
        val r = ring()
        val rotated = rotate(records(r), r)
        assertEquals(listOf(3, 3, 3), rotated.map { it.kekVersion })
        assertEquals("unwrap with v3 gives back the original DEKs", listOf(111, 222, 333),
            rotated.map { unwrap(r.keks.getValue(3), it.wrappedDek) })
    }

    @Test fun `the ciphertext is never touched`() {
        val r = ring()
        assertEquals(listOf("ct-a", "ct-b", "ct-c"), rotate(records(r), r).map { it.ciphertext })
    }

    @Test fun `records already on the current KEK are returned as they are`() {
        val r = ring()
        val before = records(r)
        assertSame("no copy for a record that needs no work", before[2], rotate(before, r)[2])
    }

    @Test fun `a record whose KEK is gone cannot be rotated`() {
        val r = ring()
        val orphan = listOf(Record("x", 9, 42, "ct-x"))
        assertThrows(IllegalStateException::class.java) { rotate(orphan, r) }
    }

    @Test fun `an old KEK can be retired only when nothing uses it`() {
        val r = ring()
        val before = records(r)
        assertThrows("record a still uses v1", IllegalStateException::class.java) { retire(r, 1, before) }
        assertThrows("new data uses v3", IllegalStateException::class.java) { retire(r, 3, before) }
        val after = rotate(before, r)
        retire(r, 1, after)
        assertFalse("v1 is gone", 1 in r.keks)
        assertEquals("data still opens", 111, unwrap(r.keks.getValue(3), after[0].wrappedDek))
    }
}
