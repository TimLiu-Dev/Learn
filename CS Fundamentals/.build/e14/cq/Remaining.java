import java.util.List;

public class Remaining {
    public static void main(String[] args) {
        long deadline = 1_000;           // ms, set once by the client
        long now = 0;
        StringBuilder sent = new StringBuilder();
        for (String hop : List.of("A", "B", "C")) {
            now += 300;                  // each hop works 300 ms before calling the next
            sent.append(hop).append('=').append(deadline - now).append(' ');
        }
        System.out.println(sent.toString().trim());
    }
}
