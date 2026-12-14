package chat

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FramesTest {
    /** Hands out at most one byte per read(), like the worst-case TCP stream. */
    private class Trickle(bytes: ByteArray) : InputStream() {
        private val inner = ByteArrayInputStream(bytes)
        override fun read(): Int = inner.read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = if (len == 0) 0 else inner.read(b, off, 1)
    }

    @Test
    fun `reads frames that arrive one byte at a time`() {
        val input = DataInputStream(Trickle(encodeFrame("JOIN lobby") + encodeFrame("WHO lobby")))
        assertEquals("JOIN lobby", decodeUtf8(readFrame(input)!!))
        assertEquals("WHO lobby", decodeUtf8(readFrame(input)!!))
        assertNull(readFrame(input), "a clean end of stream between frames")
    }

    @Test
    fun `the length is unsigned and capped at MAX_FRAME`() {
        val ok = DataInputStream(ByteArrayInputStream(byteArrayOf(0, 0, 0x10, 0) + ByteArray(MAX_FRAME)))
        assertEquals(MAX_FRAME, readFrame(ok)!!.size)
        val tooBig = DataInputStream(ByteArrayInputStream(byteArrayOf(0, 0, 0x10, 1)))
        assertFailsWith<FrameTooLarge> { readFrame(tooBig) }
        val negative = DataInputStream(ByteArrayInputStream(byteArrayOf(0x80.toByte(), 0, 0, 0)))
        assertEquals(2_147_483_648L, assertFailsWith<FrameTooLarge> { readFrame(negative) }.length)
    }

    @Test
    fun `strict UTF-8 decoding`() {
        assertNull(decodeUtf8(byteArrayOf(0xC3.toByte(), 0x28)))
        assertEquals("é", decodeUtf8("é".encodeToByteArray()))
        assertContentEquals(byteArrayOf(0, 0, 0, 2, 0xC3.toByte(), 0xA9.toByte()), encodeFrame("é"))
    }
}
