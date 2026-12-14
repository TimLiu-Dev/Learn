import java.util.Random;
import java.util.zip.Deflater;

public class Grow {
    public static void main(String[] args) {
        byte[] data = new byte[1000];
        new Random(7).nextBytes(data);
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION, true);
        d.setInput(data);
        d.finish();
        byte[] buf = new byte[2000];
        int n = d.deflate(buf);
        d.end();
        System.out.println(n > data.length);
    }
}
