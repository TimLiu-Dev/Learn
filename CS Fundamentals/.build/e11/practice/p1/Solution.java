import java.util.*;

public class Practice {
    record Event(String type, String data) {}

    static List<Event> parseSse(String body) {
        List<Event> events = new ArrayList<>();
        String type = "";
        StringBuilder data = new StringBuilder();
        for (String line : body.split("\n", -1)) {
            if (line.isEmpty()) {                                 // blank line: dispatch
                if (data.length() > 0) {
                    data.setLength(data.length() - 1);            // drop the one trailing \n
                    events.add(new Event(type.isEmpty() ? "message" : type, data.toString()));
                }
                type = "";
                data.setLength(0);
            } else if (!line.startsWith(":")) {                   // ":" starts a comment
                int colon = line.indexOf(':');
                String field = colon < 0 ? line : line.substring(0, colon);
                String value = colon < 0 ? "" : line.substring(colon + 1);
                if (value.startsWith(" ")) value = value.substring(1);   // one space only
                if (field.equals("event")) type = value;
                else if (field.equals("data")) data.append(value).append('\n');
            }
        }
        return events;                                            // anything still buffered is discarded
    }

    static String text(List<Event> events) {
        StringBuilder sb = new StringBuilder();
        for (Event e : events) if (e.type().equals("delta")) sb.append(e.data());
        return sb.toString();
    }

    // CHECKS
    public static void main(String[] args) {
        check("an event without a type is a message", List.of(new Event("message", "hi")), () -> parseSse("data: hi\n\n"));
        check("deltas join into the answer", "Hello",
            () -> text(parseSse("event: delta\ndata: Hel\n\nevent: delta\ndata: lo\n\nevent: done\ndata: 2 tokens\n\n")));
        check("comments are skipped and only one space is dropped", List.of(new Event("message", " x")),
            () -> parseSse(": keep-alive\ndata:  x\n\n"));
        check("several data lines make one multi-line event", List.of(new Event("message", "a\nb")), () -> parseSse("data: a\ndata: b\n\n"));
        check("an event with no data is not dispatched", List.of(), () -> parseSse("event: ping\n\n"));
        check("an event cut off before its blank line is discarded", List.of(new Event("delta", "Hel")),
            () -> parseSse("event: delta\ndata: Hel\n\nevent: delta\ndata: lo"));
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
