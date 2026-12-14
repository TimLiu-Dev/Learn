public class Percentile {
    public static void main(String[] args) {
        double[] runs = {12, 14, 15, 15, 16, 18, 19, 21, 24, 40};   // sorted totals, in hours
        double truncated = runs[(int) (0.9 * runs.length)];
        double nearestRank = runs[(int) Math.ceil(0.9 * runs.length) - 1];
        System.out.println(truncated + " " + nearestRank);
    }
}
