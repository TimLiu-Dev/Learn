import java.util.function.DoubleUnaryOperator;

public class Strips {
    public static void main(String[] args) {
        DoubleUnaryOperator f = x -> x * x * x;          // the area under x³ on [0, 4] is exactly 64
        double a = 0, b = 4, h = 2;                      // 2 strips
        double trap = h * (f.applyAsDouble(a) / 2 + f.applyAsDouble(a + h) + f.applyAsDouble(b) / 2);
        double simp = h / 3 * (f.applyAsDouble(a) + 4 * f.applyAsDouble(a + h) + f.applyAsDouble(b));
        System.out.println(trap + " " + simp);
    }
}
