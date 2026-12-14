import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;

// Peek inside java.util.TreeMap's private red-black tree. Run with:
//   java --add-opens java.base/java.util=ALL-UNNAMED TreeMapPeek.java
public class TreeMapPeek {
    static Field root, left, right, color, key;

    static String shape(Object e) throws Exception {          // red nodes get a *, as in (1 2 3*)
        if (e == null) return ".";
        String k = key.get(e) + ((boolean) color.get(e) ? "" : "*");   // TreeMap: BLACK = true, RED = false
        Object l = left.get(e), r = right.get(e);
        if (l == null && r == null) return k;
        return "(" + shape(l) + " " + k + " " + shape(r) + ")";
    }

    static int height(Object e) throws Exception {
        return e == null ? 0 : 1 + Math.max(height(left.get(e)), height(right.get(e)));
    }

    public static void main(String[] args) throws Exception {
        root = TreeMap.class.getDeclaredField("root");
        Class<?> entry = Class.forName("java.util.TreeMap$Entry");
        left = entry.getDeclaredField("left"); right = entry.getDeclaredField("right");
        color = entry.getDeclaredField("color"); key = entry.getDeclaredField("key");
        for (Field f : new Field[] {root, left, right, color, key}) f.setAccessible(true);

        for (int n : new int[] {2, 3, 7}) {
            TreeMap<Integer, String> m = new TreeMap<>();
            for (int k = 1; k <= n; k++) m.put(k, "v");
            System.out.println("TreeMap 1.." + n + ": " + shape(root.get(m)));
        }
        for (int n : new int[] {1_000, 1_000_000}) {
            TreeMap<Integer, String> m = new TreeMap<>();
            for (int k = 1; k <= n; k++) m.put(k, "v");
            System.out.println("TreeMap sorted 1.." + n + ": height " + height(root.get(m)));
        }
        List<Integer> shuffled = new ArrayList<>();
        for (int k = 1; k <= 1_000_000; k++) shuffled.add(k);
        Collections.shuffle(shuffled, new Random(42));
        TreeMap<Integer, String> m = new TreeMap<>();
        for (int k : shuffled) m.put(k, "v");
        System.out.println("TreeMap shuffled 1..1000000: height " + height(root.get(m)));
    }
}
