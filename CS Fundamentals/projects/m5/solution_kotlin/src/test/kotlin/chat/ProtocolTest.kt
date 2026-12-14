package chat

import kotlin.test.Test
import kotlin.test.assertEquals

class ProtocolTest {
    @Test
    fun `parses every command`() {
        assertEquals(Command.Auth("a.b.c"), parseCommand("AUTH a.b.c"))
        assertEquals(Command.Join("lobby"), parseCommand("JOIN lobby"))
        assertEquals(Command.Leave("lobby"), parseCommand("LEAVE lobby"))
        assertEquals(Command.Who("lobby"), parseCommand("WHO lobby"))
        assertEquals(Command.Quit, parseCommand("QUIT"))
    }

    @Test
    fun `MSG text is everything after the room, spaces included`() {
        assertEquals(Command.Msg("lobby", "hello,  world "), parseCommand("MSG lobby hello,  world "))
    }

    @Test
    fun `argument errors`() {
        assertEquals(Err(400, "bad_args"), parseCommand("JOIN"))
        assertEquals(Err(400, "bad_args"), parseCommand("JOIN "))
        assertEquals(Err(400, "bad_args"), parseCommand("JOIN a b"))
        assertEquals(Err(400, "bad_args"), parseCommand("QUIT now"))
        assertEquals(Err(400, "bad_args"), parseCommand("MSG lobby"))
        assertEquals(Err(400, "bad_room"), parseCommand("JOIN bad/room"))
        assertEquals(Err(400, "bad_room"), parseCommand("WHO " + "r".repeat(33)))
        assertEquals(Err(400, "unknown_command"), parseCommand("join lobby"))
        assertEquals(Err(400, "unknown_command"), parseCommand(""))
    }

    @Test
    fun `text rules count UTF-8 bytes and reject control characters`() {
        assertEquals(Err(400, "bad_text"), parseCommand("MSG lobby "))
        assertEquals(Err(400, "bad_text"), parseCommand("MSG lobby a\tb"))
        assertEquals(Command.Msg("r", "é".repeat(2000)), parseCommand("MSG r " + "é".repeat(2000)))
        assertEquals(Err(400, "text_too_long"), parseCommand("MSG r " + "é".repeat(2001)))
    }
}
