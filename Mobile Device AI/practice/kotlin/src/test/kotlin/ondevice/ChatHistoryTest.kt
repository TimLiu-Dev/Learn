package ondevice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChatHistoryTest {
    private val system = ChatMessage(Role.SYSTEM, "rules", 10)
    private val q1 = ChatMessage(Role.USER, "q1", 10)
    private val a1 = ChatMessage(Role.MODEL, "a1", 10)
    private val q2 = ChatMessage(Role.USER, "q2", 10)
    private val a2 = ChatMessage(Role.MODEL, "a2", 10)
    private val q3 = ChatMessage(Role.USER, "q3", 10)
    private val chat = listOf(system, q1, a1, q2, a2, q3)

    @Test fun `keeps everything when it fits`() = assertEquals(chat, trimHistory(chat, 60))

    @Test fun `drops the oldest turn first`() =
        assertEquals(listOf(system, q2, a2, q3), trimHistory(chat, 50))

    @Test fun `never keeps a reply without its question`() =
        // 35 tokens would fit system + a2 + q3, but a2 without q2 makes no sense.
        assertEquals(listOf(system, q3), trimHistory(chat, 35))

    @Test fun `complains when the newest message is too long`() {
        assertFailsWith<IllegalArgumentException> { trimHistory(chat, 15) }
        assertEquals(listOf(system), trimHistory(listOf(system), 15))
    }

    @Test fun `does not skip a big turn to keep an older one`() {
        val big = ChatMessage(Role.USER, "big", 100)
        assertEquals(listOf(system, q3), trimHistory(listOf(system, q1, a1, big, q3), 60))
    }
}
