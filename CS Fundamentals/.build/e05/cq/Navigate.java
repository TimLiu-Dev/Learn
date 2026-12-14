import java.util.concurrent.ConcurrentSkipListMap;

public class Navigate {
    public static void main(String[] args) {
        var map = new ConcurrentSkipListMap<Integer, String>();
        for (int k : new int[] {30, 10, 20, 40}) map.put(k, "v" + k);
        System.out.println(map.firstKey() + " " + map.ceilingKey(25) + " " + map.headMap(30).keySet());
    }
}
