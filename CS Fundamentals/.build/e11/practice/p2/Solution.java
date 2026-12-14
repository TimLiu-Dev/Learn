import java.util.*;
import java.util.function.Function;

public class Practice {
    record ToolCall(String id, String name, Map<String, String> args) {}
    record Msg(String role, String content, String callId) {}

    sealed interface Reply permits Answer, Calls {}
    record Answer(String text) implements Reply {}
    record Calls(List<ToolCall> calls) implements Reply {}

    interface Model { Reply reply(List<Msg> history); }

    static String runAgent(Model model, Map<String, Function<Map<String, String>, String>> tools, String question, int maxSteps) {
        List<Msg> history = new ArrayList<>(List.of(new Msg("user", question, null)));
        for (int step = 0; step < maxSteps; step++) {
            Reply reply = model.reply(history);
            if (reply instanceof Answer a) return a.text();
            for (ToolCall call : ((Calls) reply).calls()) {
                Function<Map<String, String>, String> tool = tools.get(call.name());   // only tools we registered
                String result;
                if (tool == null) result = "ERROR: unknown tool " + call.name();
                else try { result = tool.apply(call.args()); } catch (IllegalArgumentException e) { result = "ERROR: " + e.getMessage(); }
                history.add(new Msg("tool", result, call.id()));
            }
        }
        return "STOPPED after " + maxSteps + " steps";
    }

    // CHECKS
    static final Map<String, Function<Map<String, String>, String>> WEATHER = Map.of("weather", args -> {
        String city = args.get("city");
        if (city == null) throw new IllegalArgumentException("city is required");
        return "12C in " + city;
    });

    static Model oneCall(String name, Map<String, String> args) {
        return history -> {
            Msg last = history.get(history.size() - 1);
            return last.role().equals("tool") ? new Answer("Model saw: " + last.content()) : new Calls(List.of(new ToolCall("c1", name, args)));
        };
    }

    public static void main(String[] args) {
        check("a tool result goes back to the model", "Model saw: 12C in Oslo",
            () -> runAgent(oneCall("weather", Map.of("city", "Oslo")), WEATHER, "Weather in Oslo?", 5));
        check("an unknown tool becomes an error the model can read", "Model saw: ERROR: unknown tool delete_all",
            () -> runAgent(oneCall("delete_all", Map.of()), WEATHER, "Clean up", 5));
        check("bad arguments become an error, not a crash", "Model saw: ERROR: city is required",
            () -> runAgent(oneCall("weather", Map.of()), WEATHER, "Weather?", 5));
        int[] runs = {0};
        Model loop = history -> new Calls(List.of(new ToolCall("c", "poll", Map.of())));
        check("a model that never stops is stopped", "STOPPED after 3 steps",
            () -> runAgent(loop, Map.of("poll", a -> { runs[0]++; return "pending"; }), "Is it done?", 3));
        check("the tool ran once per step", 3, () -> runs[0]);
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
