public class Covariant {
    public static void main(String[] args) {
        Object[] objs = new String[1];          // compiles: Java arrays are covariant
        try {
            objs[0] = 42;                       // compiles too: an Integer is an Object
            System.out.println("stored " + objs[0]);
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
