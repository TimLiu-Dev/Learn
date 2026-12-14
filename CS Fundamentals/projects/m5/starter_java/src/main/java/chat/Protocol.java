package chat;

/**
 * The protocol grammar as a pure function: one frame's text in, a command (or the error to send) out.
 * No sockets here, so it's quick to unit-test. Shape the types as you like; this is one start.
 */
public final class Protocol {
    private Protocol() { }

    public sealed interface Command permits Join { }

    public record Join(String room) implements Command { }
    // AUTH, LEAVE, MSG, WHO, QUIT …

    public static Command parse(String line) {
        throw new UnsupportedOperationException("TODO Milestone 2: parse '" + line + "' following the spec's grammar");
    }
}
