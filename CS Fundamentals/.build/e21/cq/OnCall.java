import java.util.*;

public class OnCall {
    public static void main(String[] args) {
        Map<String, Integer> db = new HashMap<>(Map.of("alice", 1, "bob", 1));
        Map<String, Integer> snap1 = new HashMap<>(db);           // T1 begins: its snapshot
        Map<String, Integer> snap2 = new HashMap<>(db);           // T2 begins: same snapshot
        if (snap1.get("alice") + snap1.get("bob") >= 2) db.put("alice", 0);   // T1 commits: wrote only alice
        if (snap2.get("alice") + snap2.get("bob") >= 2) db.put("bob", 0);     // T2 commits: wrote only bob
        System.out.println(db.get("alice") + db.get("bob"));
    }
}
