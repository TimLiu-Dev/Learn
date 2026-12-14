public class Cosine {
    static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i]; }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public static void main(String[] args) {
        System.out.println(cosine(new double[] {3, 4}, new double[] {6, 8}) + " " + cosine(new double[] {1, 0}, new double[] {-2, 0}));
    }
}
