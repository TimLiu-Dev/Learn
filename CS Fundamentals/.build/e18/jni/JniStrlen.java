public class JniStrlen {
    static { System.loadLibrary("jnistrlen"); }   // finds libjnistrlen.dylib on java.library.path

    static native long strlen(String s);          // body is in C

    public static void main(String[] args) {
        System.out.println("strlen(\"Hello\") = " + strlen("Hello"));
    }
}
