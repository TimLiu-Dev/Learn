import java.util.List;

public class Replay {
    sealed interface Event permits Deposited, Withdrew {}
    record Deposited(int cents) implements Event {}
    record Withdrew(int cents) implements Event {}

    static int balance(List<Event> events) {
        int b = 0;
        for (Event e : events) {
            b = switch (e) {
                case Deposited d -> b + d.cents();
                case Withdrew w -> b - w.cents();
            };
        }
        return b;
    }

    public static void main(String[] args) {
        List<Event> log = List.of(new Deposited(500), new Withdrew(200), new Deposited(50), new Withdrew(100));
        System.out.println(balance(log.subList(0, 2)) + " " + balance(log));
    }
}
