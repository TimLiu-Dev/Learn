public class Wrap {
    public static void main(String[] args) {
        int a = Integer.MAX_VALUE, b = 1, c = -1;
        int left = (a + b) + c;     // overflows in the middle
        int right = a + (b + c);
        System.out.println(left == right);
    }
}
