import java.util.Arrays;
import java.util.Locale;

public class Transform {
    // A rows x cols matrix stored row by row in one double[]: entry (i, j) lives at a[i * cols + j].
    record Matrix(int rows, int cols, double[] a) {
        Matrix(int rows, int cols) { this(rows, cols, new double[rows * cols]); }
        double get(int i, int j) { return a[i * cols + j]; }
        void set(int i, int j, double v) { a[i * cols + j] = v; }

        double[] times(double[] x) {                            // y[i] = row i · x
            if (cols != x.length) throw new IllegalArgumentException();
            double[] y = new double[rows];
            for (int i = 0; i < rows; i++) for (int k = 0; k < cols; k++) y[i] += get(i, k) * x[k];
            return y;
        }

        Matrix times(Matrix b) {                                // (AB)[i, j] = row i of A · column j of B
            if (cols != b.rows) throw new IllegalArgumentException();
            Matrix c = new Matrix(rows, b.cols);
            for (int i = 0; i < rows; i++) for (int k = 0; k < cols; k++) for (int j = 0; j < b.cols; j++)
                c.set(i, j, c.get(i, j) + get(i, k) * b.get(k, j));
            return c;
        }

        Matrix transpose() {
            Matrix t = new Matrix(cols, rows);
            for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) t.set(j, i, get(i, j));
            return t;
        }

        @Override public boolean equals(Object o) {             // a record compares arrays by reference, so override
            return o instanceof Matrix m && rows == m.rows && cols == m.cols && Arrays.equals(a, m.a);
        }
        @Override public int hashCode() { return Arrays.hashCode(a); }
        @Override public String toString() {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < rows; i++) {
                sb.append(i > 0 ? " [" : "[");
                for (int j = 0; j < cols; j++) sb.append(j > 0 ? ", " : "").append(String.format(Locale.ROOT, "%.0f", get(i, j)));
                sb.append("]");
            }
            return sb.append("]").toString();
        }

        static Matrix of(double[]... rows) {
            Matrix m = new Matrix(rows.length, rows[0].length);
            for (int i = 0; i < rows.length; i++) System.arraycopy(rows[i], 0, m.a, i * m.cols, m.cols);
            return m;
        }
        static Matrix identity(int n) {
            Matrix m = new Matrix(n, n);
            for (int i = 0; i < n; i++) m.set(i, i, 1);
            return m;
        }
    }

    static String show(double[] x) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < x.length; i++) sb.append(i > 0 ? ", " : "").append(String.format(Locale.ROOT, "%.0f", x[i]));
        return sb.append(")").toString();
    }

    public static void main(String[] args) {
        Matrix rot = Matrix.of(new double[] {0, -1}, new double[] {1, 0});      // turn 90 degrees anticlockwise
        Matrix stretch = Matrix.of(new double[] {2, 0}, new double[] {0, 1});   // double every x
        System.out.println("rot * (1, 0) = " + show(rot.times(new double[] {1, 0})) + "   rot * (0, 1) = " + show(rot.times(new double[] {0, 1})));
        double[] x = {1, 1};
        System.out.println("stretch * (rot * x) = " + show(stretch.times(rot.times(x))));
        System.out.println("(stretch * rot) * x = " + show(stretch.times(rot).times(x)));
        System.out.println("stretch * rot = " + stretch.times(rot) + "   rot * stretch = " + rot.times(stretch));
        System.out.println("(rot * stretch) * x = " + show(rot.times(stretch).times(x)));
        System.out.println("rot * rot^T = " + rot.times(rot.transpose()));
        System.out.println("(stretch*rot)^T == rot^T * stretch^T: " + stretch.times(rot).transpose().equals(rot.transpose().times(stretch.transpose())));
        Matrix wide = Matrix.of(new double[] {1, 2, 3}, new double[] {4, 5, 6});  // 2 x 3
        System.out.println("wide (2x3) * wide^T (3x2) = " + wide.times(wide.transpose()) + "   wide * I3 == wide: " + wide.times(Matrix.identity(3)).equals(wide));
    }
}
