public class NoPoly {
    static <T> T id(T x) { return x; }        // a generic method: polymorphic, like let id = \x. x

    public static void main(String[] args) {
        System.out.println(id(41) + id("ok").length());   // instantiated twice: T = Integer, then T = String
        var f = x -> x;                       // a lambda needs a target type; var gives it none
    }
}
