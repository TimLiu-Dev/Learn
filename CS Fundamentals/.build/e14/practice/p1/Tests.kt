import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class WireTest {
    private fun bytes(vararg xs: Int) = ByteArray(xs.size) { xs[it].toByte() }

    @Test fun `zigzag interleaves negatives and positives`() {
        assertEquals(listOf(0, 1, 2, 3, 4), listOf(0, -1, 1, -2, 2).map(::zigzag))
        assertEquals("protobuf.dev: -0x80000000 encodes as 0xffffffff", -1, zigzag(Int.MIN_VALUE))
    }

    @Test fun `unzigzag undoes zigzag for extreme values too`() {
        for (n in listOf(0, 1, -1, 150, -500, Int.MAX_VALUE, Int.MIN_VALUE))
            assertEquals("round trip of $n", n, unzigzag(zigzag(n)))
    }

    @Test fun `varint of small and larger numbers`() {
        assertArrayEquals(bytes(0x00), varint(0))
        assertArrayEquals(bytes(0x96, 0x01), varint(150))
        assertArrayEquals(bytes(0xac, 0x02), varint(300))
    }

    @Test fun `records skips every payload by its wire type`() {
        val msg = bytes(0x08, 0x96, 0x01,                     // 1: VARINT 150
            0x12, 0x02, 0x68, 0x69,                             // 2: LEN "hi"
            0x1d, 1, 2, 3, 4,                                   // 3: I32
            0x21, 1, 2, 3, 4, 5, 6, 7, 8,                       // 4: I64
            0x28, 0x01)                                         // 5: VARINT 1
        assertEquals(listOf("1:VARINT", "2:LEN", "3:I32", "4:I64", "5:VARINT"), records(msg))
    }

    @Test fun `records reads a two-byte tag`() {
        assertEquals(listOf("16:LEN"), records(bytes(0x82, 0x01, 0x01, 0x41)))
    }
}
