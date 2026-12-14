public class Slide {
    public static void main(String[] args) {
        int size = 60, slide = 15, t = 100;
        StringBuilder starts = new StringBuilder();
        for (int s = t - Math.floorMod(t, slide); s > t - size; s -= slide) starts.insert(0, s + " ");
        System.out.println(starts.toString().trim());
    }
}
