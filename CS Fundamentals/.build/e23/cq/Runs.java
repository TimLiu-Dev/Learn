import java.util.Arrays;

public class Runs {
    static int runs(int[] a) {
        int r = a.length == 0 ? 0 : 1;
        for (int i = 1; i < a.length; i++) if (a[i] != a[i - 1]) r++;
        return r;
    }

    public static void main(String[] args) {
        int[] country = {2, 1, 2, 1, 1, 2, 3, 3};
        int before = runs(country);
        Arrays.sort(country);
        System.out.println(before + " " + runs(country));
    }
}
