public class Signed {
    public static void main(String[] args) {
        byte b = (byte) 0xE5;              // the first byte of a LEB128 number
        System.out.println(b + " " + (b & 0xff));
    }
}
