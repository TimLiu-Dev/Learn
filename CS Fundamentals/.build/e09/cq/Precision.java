public class Precision {
    public static void main(String[] args) {
        int tp = 90, fp = 495;
        double precision = tp / (tp + fp);
        System.out.println(precision);
    }
}
