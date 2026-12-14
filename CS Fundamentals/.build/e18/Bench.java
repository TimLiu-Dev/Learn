import java.io.*;
import java.util.*;

// java Bench.java <runs> <marker> <command...>
// Runs the command <runs> times; prints the median time from launch until a line containing <marker>.
public class Bench {
    public static void main(String[] args) throws Exception {
        int runs = Integer.parseInt(args[0]);
        String marker = args[1];
        List<String> cmd = List.of(args).subList(2, args.length);
        long[] ms = new long[runs];
        for (int i = -3; i < runs; i++) {                  // 3 untimed runs warm the disk cache
            long start = System.nanoTime();
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            try (var out = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = out.readLine()) != null && !line.contains(marker)) { }
                if (line == null) throw new IllegalStateException("no line contains " + marker);
                if (i >= 0) ms[i] = (System.nanoTime() - start) / 1_000_000;
                out.transferTo(Writer.nullWriter());
            }
            if (p.waitFor() != 0) throw new IllegalStateException("exit " + p.exitValue());
        }
        Arrays.sort(ms);
        System.out.println("median " + ms[runs / 2] + " ms  (min " + ms[0] + ", max " + ms[runs - 1] + ")");
    }
}
