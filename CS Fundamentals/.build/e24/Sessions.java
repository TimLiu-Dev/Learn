import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Client requests, redirects and retries, and why the state machine must remember serial numbers (§8).
public class Sessions {
    record Command(int client, int seq, String op) {
        @Override public String toString() { return "c" + client + "#" + seq + " " + op; }
    }

    /** The replicated state machine: a key-value store that remembers each client's last serial number. */
    static class Kv {
        private record Last(int seq, String result) { }
        private final boolean dedup;
        final Map<String, Long> data = new TreeMap<>();
        private final Map<Integer, Last> sessions = new HashMap<>();   // client -> last seq applied and its result

        Kv(boolean dedup) { this.dedup = dedup; }

        String apply(Command cmd) {
            if (dedup) {
                Last last = sessions.get(cmd.client());
                if (last != null && cmd.seq() <= last.seq()) return last.result();   // already executed: answer, don't redo
            }
            String[] p = cmd.op().split(" ");
            String result = switch (p[0]) {
                case "put" -> { data.put(p[1], Long.parseLong(p[2])); yield "ok"; }
                case "add" -> {
                    long v = data.getOrDefault(p[1], 0L) + Long.parseLong(p[2]);
                    data.put(p[1], v);
                    yield Long.toString(v);
                }
                default -> throw new IllegalStateException("unknown op " + cmd.op());
            };
            sessions.put(cmd.client(), new Last(cmd.seq(), result));
            return result;
        }
    }

    sealed interface Answer permits NotLeader, Appended { }
    record NotLeader(String hint) implements Answer { }
    record Appended(int index) implements Answer { }

    static class Server {
        final String name;
        String leader;
        Server(String name, String leader) { this.name = name; this.leader = leader; }
        Answer handle(Command cmd, List<Command> log) {
            if (!name.equals(leader)) return new NotLeader(leader);
            log.add(cmd);
            return new Appended(log.size());
        }
    }

    public static void main(String[] args) {
        List<Command> log = new ArrayList<>();             // the committed log, as every server will see it
        Server n1 = new Server("n1", "n2"), n2 = new Server("n2", "n2"), n3 = new Server("n3", "n2");
        Command deposit = new Command(7, 1, "add balance 100");

        System.out.println("client -> n1: " + deposit + " = " + n1.handle(deposit, log));
        System.out.println("client -> n2: " + deposit + " = " + n2.handle(deposit, log) + "; committed, applied ... then n2 crashes before replying");
        n1.leader = "n3"; n3.leader = "n3";                // n3 wins the next election
        System.out.println("client times out, retries the SAME command at n3: = " + n3.handle(deposit, log));
        Command withdraw = new Command(7, 2, "add balance -30");
        System.out.println("client -> n3: " + withdraw + " = " + n3.handle(withdraw, log));
        System.out.println("committed log: " + log);

        for (boolean dedup : List.of(false, true)) {
            Kv kv = new Kv(dedup);
            List<String> results = log.stream().map(kv::apply).toList();
            System.out.println((dedup ? "with sessions:   " : "without sessions:") + " results " + results + ", balance " + kv.data.get("balance"));
        }
    }
}
