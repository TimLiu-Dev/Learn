package chat;

import java.nio.charset.StandardCharsets;
import java.util.function.Function;
import java.util.regex.Pattern;

/** The whole protocol grammar as a pure function: no sockets, easy to unit-test. */
public final class Protocol {
    static final Pattern ROOM_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    static final int MAX_TEXT = 4000;

    private Protocol() { }

    /** What one client frame parses to: a command, or the error to reply with. */
    public sealed interface Parsed permits Command, Err { }

    public sealed interface Command extends Parsed { }

    public record Auth(String token) implements Command { }

    public record Join(String room) implements Command { }

    public record Leave(String room) implements Command { }

    public record Msg(String room, String text) implements Command { }

    public record Who(String room) implements Command { }

    public record Quit() implements Command { }

    public record Err(int code, String reason) implements Parsed {
        @Override
        public String toString() {
            return "ERR " + code + " " + reason;
        }
    }

    public static Parsed parse(String line) {
        int space = line.indexOf(' ');
        String word = space < 0 ? line : line.substring(0, space);
        String rest = space < 0 ? null : line.substring(space + 1);
        return switch (word) {
            case "AUTH" -> oneArg(rest) == null ? new Err(400, "bad_args") : new Auth(rest);
            case "JOIN" -> room(rest, Join::new);
            case "LEAVE" -> room(rest, Leave::new);
            case "WHO" -> room(rest, Who::new);
            case "QUIT" -> rest == null ? new Quit() : new Err(400, "bad_args");
            case "MSG" -> msg(rest);
            default -> new Err(400, "unknown_command");
        };
    }

    private static String oneArg(String rest) {
        return rest == null || rest.isEmpty() || rest.contains(" ") ? null : rest;
    }

    private static Parsed room(String rest, Function<String, Command> make) {
        String name = oneArg(rest);
        if (name == null) return new Err(400, "bad_args");
        return ROOM_NAME.matcher(name).matches() ? make.apply(name) : new Err(400, "bad_room");
    }

    private static Parsed msg(String rest) {
        int space = rest == null ? -1 : rest.indexOf(' ');
        if (space < 0) return new Err(400, "bad_args");
        String room = rest.substring(0, space);
        String text = rest.substring(space + 1);
        if (!ROOM_NAME.matcher(room).matches()) return new Err(400, "bad_room");
        if (text.isEmpty() || text.chars().anyMatch(Character::isISOControl)) return new Err(400, "bad_text");
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_TEXT) return new Err(400, "text_too_long");
        return new Msg(room, text);
    }
}
