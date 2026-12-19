import java.nio.charset.StandardCharsets;

public class Sizes {
    static class Person {
        final String name; int age;
        Person(String name, int age) { this.name = name; this.age = age; }
        Person copy() { return new Person(name, age); }
    }

    static int sizeInFunction(int[] a) { return a.length; }   // an array always knows its length

    public static void main(String[] args) {
        System.out.println("byte " + Byte.BYTES + ", short " + Short.BYTES + ", int " + Integer.BYTES
                + ", long " + Long.BYTES + ", char " + Character.BYTES);

        int[] a = {10, 20, 30, 40};
        System.out.println("a.length = " + a.length + " here, " + sizeInFunction(a) + " inside a method");
        try {
            a[4] = 50;                                  // C would write past the end
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("a[4]: " + e.getMessage());
        }

        String s = "naïve";
        System.out.println("length " + s.length() + " chars, " + s.getBytes(StandardCharsets.UTF_8).length
                + " UTF-8 bytes, no terminator");

        Person ada = new Person("Ada", 36);
        Person alias = ada;                             // copies the reference, like a C pointer
        Person copy = ada.copy();                       // copies the object, like a C struct assignment
        alias.age = 99;
        copy.age = 37;
        System.out.println("ada.age " + ada.age + ", copy.age " + copy.age);
    }
}
