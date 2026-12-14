import java.util.*;

public class Compat {
    // key "a": who holds which lock. true = exclusive (X), false = shared (S)
    static Map<Integer, Boolean> holders = new HashMap<>();

    static String request(int tx, boolean exclusive) {
        for (var h : holders.entrySet())
            if (h.getKey() != tx && (exclusive || h.getValue())) return "waits";
        holders.put(tx, exclusive);
        return "granted";
    }

    public static void main(String[] args) {
        System.out.print(request(1, false) + " ");   // T1 wants S
        System.out.print(request(2, false) + " ");   // T2 wants S
        System.out.print(request(3, true) + " ");    // T3 wants X
        System.out.println(request(1, true));        // T1 wants to upgrade to X
    }
}
