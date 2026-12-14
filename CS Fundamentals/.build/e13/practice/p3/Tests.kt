import org.junit.Assert.assertEquals
import org.junit.Test

class FramesTest {
    @Test fun `a small DATA header on stream 3`() {
        assertEquals(listOf(0, 0, 5, 0, 1, 0, 0, 0, 3), encodeHeader(5, DATA, END_STREAM, 3).map { it.toInt() and 0xff })
    }

    @Test fun `length uses three bytes and the reserved bit is cleared`() {
        assertEquals(listOf(0x01, 0x11, 0x70, 1, 4, 0x7f, 0xff, 0xff, 0xff),
            encodeHeader(70000, HEADERS, 0x4, -1).map { it.toInt() and 0xff })
    }

    @Test fun `interleaved streams come apart, in completion order`() {
        val frames = listOf(
            Frame(HEADERS, 0x4, 1, ""), Frame(HEADERS, 0x4, 3, ""),
            Frame(DATA, 0, 1, "hel"), Frame(DATA, 0, 3, "wor"),
            Frame(DATA, END_STREAM, 3, "ld"), Frame(DATA, END_STREAM, 1, "lo"))
        val result = demux(frames)
        assertEquals(mapOf(3 to "world", 1 to "hello"), result)
        assertEquals("stream 3 finished first", listOf(3, 1), result.keys.toList())
    }

    @Test fun `stream 0 is ignored and HEADERS can end a stream with no body`() {
        val frames = listOf(Frame(0x4, 0, 0, "settings"), Frame(HEADERS, 0x4 or END_STREAM, 5, ""))
        assertEquals(mapOf(5 to ""), demux(frames))
    }

    @Test fun `an unfinished stream is not returned`() {
        val frames = listOf(Frame(DATA, 0, 7, "partial"), Frame(DATA, END_STREAM, 9, "ok"))
        assertEquals(mapOf(9 to "ok"), demux(frames))
    }
}
