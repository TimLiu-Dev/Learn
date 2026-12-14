package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class UsersAndWatcherTest {
    private static Path usersFile(String... lines) throws Exception {
        Path p = Files.createTempFile("users", ".txt");
        Files.writeString(p, String.join("\n", lines));
        return p;
    }

    @Test
    void aUsersLineChecksItsOwnPasswordWithItsOwnIterationCount() throws Exception {
        byte[] salt = new byte[16];
        for (int i = 0; i < 16; i++) salt[i] = (byte) i;
        byte[] hash = UserStore.pbkdf2("secret", salt, 1000);
        var b64 = Base64.getEncoder();
        var store = UserStore.load(usersFile("# comment", "", "ann:1000:" + b64.encodeToString(salt) + ":" + b64.encodeToString(hash)));
        assertTrue(store.verify("ann", "secret"));
        assertFalse(store.verify("ann", "Secret"));
        assertFalse(store.verify("bob", "secret"), "unknown user");
    }

    @Test
    void aMalformedLineNamesItsLineNumber() {
        var e = assertThrows(UsageError.class, () -> UserStore.load(usersFile("# header", "ann:lots:AAAA:BBBB")));
        assertTrue(e.getMessage().contains("line 2"), e.getMessage());
    }

    @Test
    void aWatcherGetsTheRoomsEventsWithConsecutiveIds() throws Exception {
        Room room = new Room("r");
        Watcher watcher = new Watcher(10);
        room.watch(watcher);
        Member member = new Member() {
            @Override public String name() { return "ann"; }
            @Override public boolean isOpen() { return true; }
            @Override public void reply(String line) { }
            @Override public void deliver(long seq, String line) { }
        };
        room.join(member);
        room.say(member, "hi");
        assertEquals("id: 1\ndata: JOINED r ann\n\n", watcher.outbox.take());
        assertEquals("id: 2\ndata: MSG r ann hi\n\n", watcher.outbox.take());
    }
}
