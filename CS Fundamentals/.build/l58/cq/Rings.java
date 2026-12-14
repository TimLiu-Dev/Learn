import java.util.List;
import java.util.Map;

public class Rings {
    public static void main(String[] args) {
        Map<String, Integer> ring = Map.of("domain", 0, "app", 1, "web", 2, "sqlite", 2);
        List<String[]> deps = List.of(
                new String[] {"web", "app"},
                new String[] {"app", "domain"},
                new String[] {"sqlite", "web"},
                new String[] {"domain", "app"});
        int broken = 0;
        for (String[] d : deps) {
            if (ring.get(d[1]) > ring.get(d[0])) broken++;    // points outward
        }
        System.out.println(broken);
    }
}
