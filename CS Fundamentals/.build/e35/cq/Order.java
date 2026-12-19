import java.util.function.Supplier;

public class Order {
    static int say(String s, int v) { System.out.print(s); return v; }

    static int first(int a, int b) { return a; }                                     // call-by-value
    static int firstLazy(Supplier<Integer> a, Supplier<Integer> b) { return a.get(); } // call-by-name, by hand

    public static void main(String[] args) {
        int x = first(say("a", 1), say("b", 2));
        int y = firstLazy(() -> say("c", 3), () -> say("d", 4));
        System.out.println(" " + (x + y));
    }
}
