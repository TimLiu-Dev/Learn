package raft;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** A client command. seq > 0 means it comes from a client session; seq = 0 is internal (the leader's no-op). */
record Command(int client, int seq, String op) {
    @Override public String toString() { return seq == 0 ? op : "c" + client + "#" + seq + " " + op; }
}

/** The replicated state machine: a key-value store that remembers each client's last serial number (§8). */
public class Kv {
    private record Last(int seq, String result) { }
    private final boolean dedup;
    final Map<String, Long> data = new TreeMap<>();
    private final Map<Integer, Last> sessions = new HashMap<>();     // client -> last seq applied and its result

    Kv(boolean dedup) { this.dedup = dedup; }

    String apply(Command cmd) {
        if (cmd.op().equals("noop")) return "";
        if (dedup && cmd.seq() > 0) {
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
        if (cmd.seq() > 0) sessions.put(cmd.client(), new Last(cmd.seq(), result));
        return result;
    }
}
