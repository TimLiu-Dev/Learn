public class Trunc {
    public static void main(String[] args) {
        double x = -0.5;                    // half a pixel left of the screen
        int a = (int) x;
        int b = (int) Math.floor(x);
        System.out.println(a + " " + b);
    }
}
