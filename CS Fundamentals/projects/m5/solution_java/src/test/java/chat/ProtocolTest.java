package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import chat.Protocol.Err;
import org.junit.jupiter.api.Test;

class ProtocolTest {
    @Test
    void parsesEveryCommand() {
        assertEquals(new Protocol.Auth("a.b.c"), Protocol.parse("AUTH a.b.c"));
        assertEquals(new Protocol.Join("lobby"), Protocol.parse("JOIN lobby"));
        assertEquals(new Protocol.Leave("lobby"), Protocol.parse("LEAVE lobby"));
        assertEquals(new Protocol.Who("lobby"), Protocol.parse("WHO lobby"));
        assertEquals(new Protocol.Quit(), Protocol.parse("QUIT"));
        assertEquals(new Protocol.Msg("lobby", "hello,  world "), Protocol.parse("MSG lobby hello,  world "));
    }

    @Test
    void argumentErrors() {
        assertEquals(new Err(400, "bad_args"), Protocol.parse("JOIN"));
        assertEquals(new Err(400, "bad_args"), Protocol.parse("JOIN a b"));
        assertEquals(new Err(400, "bad_args"), Protocol.parse("QUIT now"));
        assertEquals(new Err(400, "bad_args"), Protocol.parse("MSG lobby"));
        assertEquals(new Err(400, "bad_room"), Protocol.parse("JOIN bad/room"));
        assertEquals(new Err(400, "unknown_command"), Protocol.parse("join lobby"));
        assertEquals(new Err(400, "unknown_command"), Protocol.parse(""));
    }

    @Test
    void textRulesCountUtf8BytesAndRejectControlCharacters() {
        assertEquals(new Err(400, "bad_text"), Protocol.parse("MSG lobby "));
        assertEquals(new Err(400, "bad_text"), Protocol.parse("MSG lobby a\tb"));
        assertEquals(new Protocol.Msg("r", "é".repeat(2000)), Protocol.parse("MSG r " + "é".repeat(2000)));
        assertEquals(new Err(400, "text_too_long"), Protocol.parse("MSG r " + "é".repeat(2001)));
    }
}
