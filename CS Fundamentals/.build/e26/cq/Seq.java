import java.util.*;

public class Seq {
    public static void main(String[] args) {
        Map<String, Integer> last = new HashMap<>();
        List<String> log = new ArrayList<>();
        String[][] sends = { {"p1", "0", "a"}, {"p2", "0", "x"}, {"p1", "1", "b"},
                             {"p1", "1", "b"}, {"p2", "0", "x"}, {"p1", "0", "a"} };
        for (String[] s : sends) {
            int seq = Integer.parseInt(s[1]);
            if (seq > last.getOrDefault(s[0], -1)) { last.put(s[0], seq); log.add(s[2]); }
        }
        System.out.println(log);
    }
}
