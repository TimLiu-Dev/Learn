import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// msh's jobs from the JVM: the JDK does the fork/exec, pipe and dup2 work for you.
public class Pipes {
    static String text(InputStream in) throws IOException {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        // seq 1 10 | sort -rn | head -3
        List<Process> stages = ProcessBuilder.startPipeline(List.of(
            new ProcessBuilder("seq", "1", "10"),
            new ProcessBuilder("sort", "-rn"),
            new ProcessBuilder("head", "-3")));
        System.out.print(text(stages.get(stages.size() - 1).getInputStream()));
        List<Integer> codes = new ArrayList<>();
        for (Process p : stages) codes.add(p.waitFor());
        System.out.println("exit codes: " + codes);

        // seq 5 > nums.txt, then sort -rn < nums.txt
        File nums = File.createTempFile("nums", ".txt");
        nums.deleteOnExit();
        new ProcessBuilder("seq", "5").redirectOutput(nums).start().waitFor();
        Process sorted = new ProcessBuilder("sort", "-rn").redirectInput(nums).start();
        System.out.println(text(sorted.getInputStream()).lines().toList());

        // ls nope: a non-zero exit is a value, not an exception
        Process ls = new ProcessBuilder("ls", "nope").redirectErrorStream(true).start();   // 2>&1
        System.out.println(text(ls.getInputStream()).trim() + " [exit " + ls.waitFor() + "]");

        // nosuchcmd: here the failed exec does throw
        try {
            new ProcessBuilder("nosuchcmd").start();
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }
}
