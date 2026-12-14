public class Mod {
    public static void main(String[] args) {
        int disagree = 0;
        for (int a = -3; a <= 3; a++)
            if (a % 3 != Math.floorMod(a, 3)) disagree++;
        System.out.println(disagree);
    }
}
