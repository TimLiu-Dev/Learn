package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

// The testing style for this project: plain functions (parsing, framing, tokens, a room with fake
// members) tested without sockets. The checker covers the sockets.
class StarterTest {
    @Test
    void optionsHaveTheSpecsDefaults() throws Exception {
        var o = Options.parse(new String[] {"--tcp-port", "0", "--http-port", "0", "--users", "users.txt"});
        assertEquals(Path.of("users.txt"), o.usersFile());
        assertEquals(1024, o.maxQueue());
    }

    @Test
    void aMissingUsersIsAUsageError() {
        assertThrows(UsageError.class, () -> Options.parse(new String[] {"--tcp-port", "0", "--http-port", "0"}));
    }

    @Test
    void joinParsesIntoACommand() {                // fails until you write Protocol.parse
        assertEquals(new Protocol.Join("lobby"), Protocol.parse("JOIN lobby"));
    }
}
