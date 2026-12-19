import java.util.*;

public class RedoCheck {
    record Upd(int lsn, int page) {}

    public static void main(String[] args) {
        Map<Integer, Integer> dpt = Map.of(1, 20);               // page -> recLSN, from analysis
        Map<Integer, Integer> pageLsn = Map.of(1, 25, 2, 40);    // pageLSN on disk
        List<Integer> redone = new ArrayList<>();
        for (Upd u : List.of(new Upd(10, 1), new Upd(22, 1), new Upd(30, 1), new Upd(31, 2))) {
            if (!dpt.containsKey(u.page())) continue;
            if (u.lsn() < dpt.get(u.page())) continue;
            if (pageLsn.get(u.page()) >= u.lsn()) continue;
            redone.add(u.lsn());
        }
        System.out.println(redone);
    }
}
