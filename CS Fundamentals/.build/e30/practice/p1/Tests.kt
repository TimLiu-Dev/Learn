import org.junit.Assert.*
import org.junit.Test

class MemoryTest {
    @Test fun `p + index moves by whole elements`() {
        val m = Memory(64)
        assertEquals("&ints[3] from address 100", 112, m.elementAddress(100, 3, 4))
        assertEquals("&longs[2] from address 0", 16, m.elementAddress(0, 2, 8))
        assertEquals("&chars[5] from address 7", 12, m.elementAddress(7, 5, 1))
    }

    @Test fun `ints read back from an int array in memory`() {
        val m = Memory(64)
        val values = intArrayOf(10, 200, -2, 0x12345678)
        for (i in values.indices) m.putInt(m.elementAddress(16, i, 4), values[i])
        for (i in values.indices) assertEquals("ints[$i]", values[i], m.readInt(m.elementAddress(16, i, 4)))
    }

    @Test fun `the lowest address holds the least significant byte`() {
        val m = Memory(8)
        m.putInt(0, 0x0A0B0C0D)
        assertEquals(0x0D.toByte(), m.bytes[0])
        m.bytes[0] = 0xFF.toByte()
        assertEquals("one changed byte, read back as an int", 0x0A0B0CFF, m.readInt(0))
    }

    @Test fun `strlen counts bytes up to the terminator`() {
        val m = Memory(64)
        m.putString(0, "cat")
        m.putString(10, "naïve")
        m.putString(20, "")
        assertEquals(3, m.strlen(0))
        assertEquals("ï is two UTF-8 bytes", 6, m.strlen(10))
        assertEquals(0, m.strlen(20))
        assertEquals("naïve", m.readString(10))
    }

    @Test fun `a missing terminator runs into the next string`() {
        val m = Memory(64)
        m.putString(0, "cat")
        m.putString(4, "dog")
        m.bytes[3] = '!'.code.toByte()          // overwrite cat's 0
        assertEquals("strlen walks on into dog", 7, m.strlen(0))
        assertEquals("cat!dog", m.readString(0))
    }
}
