import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public class Cme {
    public static void main(String[] args) {
        List<Integer> xs = new ArrayList<>(List.of(1, 2, 3));
        try {
            for (int x : xs) {
                if (x == 2) xs.add(4);                  // Rust refuses to compile this (E0502)
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("caught " + e);
        }
        System.out.println("after: " + xs);             // the add happened; the next step threw

        List<Integer> ys = new ArrayList<>(List.of(1, 2, 3));
        List<Integer> extra = new ArrayList<>();
        for (int y : ys) if (y == 2) extra.add(4);      // collect first...
        ys.addAll(extra);                               // ...then mutate, as in fixed.rs
        System.out.println("fixed: " + ys);
    }
}
