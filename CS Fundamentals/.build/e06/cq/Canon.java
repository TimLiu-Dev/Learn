public class Canon {
    public static void main(String[] args) {
        int[] lengths = {3, 1, 3, 2};               // symbols A, B, C, D
        int[] blCount = new int[4];
        for (int len : lengths) blCount[len]++;
        int[] nextCode = new int[4];
        int code = 0;
        for (int bits = 1; bits <= 3; bits++) {
            code = (code + blCount[bits - 1]) << 1;
            nextCode[bits] = code;
        }
        StringBuilder out = new StringBuilder();
        for (int len : lengths) {
            String s = Integer.toBinaryString(nextCode[len]++);
            out.append("0".repeat(len - s.length())).append(s).append(' ');
        }
        System.out.println(out.toString().trim());
    }
}
