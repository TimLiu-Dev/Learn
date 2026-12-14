package chat

import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoomTest {
    /** A member that records what it's given, or refuses after [capacity] frames like a full outbox. */
    private class FakeMember(override val name: String, val capacity: Int = Int.MAX_VALUE) : Member {
        val frames = mutableListOf<String>()
        var evicted = false
        override val isOpen get() = !evicted
        override fun reply(line: String) {
            if (frames.size >= capacity) evicted = true else frames += line
        }
        override fun deliver(seq: Long, line: String) = reply(line)
    }

    @Test
    fun `the reply comes before the event it causes`() {
        val room = Room("lobby")
        val ann = FakeMember("ann")
        assertTrue(room.join(ann))
        assertTrue(room.say(ann, "hi"))
        assertEquals(listOf("OK", "JOINED lobby ann", "OK", "MSG lobby ann hi"), ann.frames)
        assertFalse(room.join(ann), "joining twice")
    }

    @Test
    fun `concurrent senders, one order for every member`() {
        val room = Room("r")
        val members = (1..4).map { FakeMember("m$it") }
        members.forEach { room.join(it) }
        val start = CountDownLatch(1)
        val senders = members.map { m -> thread { start.await(); repeat(500) { room.say(m, "${m.name}-$it") } } }
        start.countDown()
        senders.forEach { it.join() }
        val views = members.map { m -> m.frames.filter { it.startsWith("MSG") } }
        assertEquals(2000, views[0].size)
        views.forEach { assertEquals(views[0], it) }
    }

    @Test
    fun `a member whose outbox is full is reported, the others still get everything`() {
        val room = Room("r")
        val slow = FakeMember("slow", capacity = 3)
        val fast = FakeMember("fast")
        room.join(slow)
        room.join(fast)
        repeat(10) { room.say(fast, "m$it") }
        assertTrue(slow.evicted)
        assertEquals(10, fast.frames.count { it.startsWith("MSG") })
    }
}
