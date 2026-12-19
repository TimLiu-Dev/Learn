public class Order {
    static double[] mul(double[] a, double[] b) {   // 2 x 2, row-major
        double[] c = new double[4];
        for (int i = 0; i < 2; i++)
            for (int k = 0; k < 2; k++)
                for (int j = 0; j < 2; j++) c[i * 2 + j] += a[i * 2 + k] * b[k * 2 + j];
        return c;
    }

    public static void main(String[] args) {
        double[] a = {0, 1, 0, 0};                  // [[0, 1], [0, 0]]
        double[] b = {0, 0, 1, 0};                  // [[0, 0], [1, 0]]
        System.out.println(mul(a, b)[0] + " " + mul(b, a)[0]);
    }
}
