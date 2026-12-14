import java.util.*;

public class NullJoin {
    public static void main(String[] args) {
        Integer[] left = {1, null, 2};
        Integer[] right = {1, 1, null, 3};
        Map<Integer, Integer> build = new HashMap<>();          // key -> how many left rows have it
        for (Integer k : left) build.merge(k, 1, Integer::sum);
        int rows = 0;
        for (Integer k : right) rows += build.getOrDefault(k, 0); // probe
        System.out.println(rows);
    }
}
