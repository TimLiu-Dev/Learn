public class ConvSize {
    // output width of a convolution over an n-wide input with a k-wide kernel
    static int out(int n, int k, int pad, int stride) {
        return (n - k + 2 * pad) / stride + 1;
    }

    public static void main(String[] args) {
        System.out.println(out(32, 5, 0, 1) + " " + out(32, 3, 1, 1) + " " + out(32, 3, 1, 2));
    }
}
