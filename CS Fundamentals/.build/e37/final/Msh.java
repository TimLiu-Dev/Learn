import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.util.ArrayList;
import java.util.List;

// msh on the JVM: same parsing rules, ProcessBuilder instead of fork/exec/pipe/dup2.
public class Msh {
    static class Stage { List<String> argv = new ArrayList<>(); String input, output; }
    static class SyntaxError extends Exception {}
    record Job(List<Stage> stages, boolean background) {}

    static Job parse(String line) throws SyntaxError {
        List<Stage> stages = new ArrayList<>(List.of(new Stage()));
        String[] words = line.trim().split("\\s+");
        boolean background = false;
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            Stage last = stages.get(stages.size() - 1);
            if (w.isEmpty()) continue;
            if (w.equals("&")) { background = true; break; }
            if (w.equals("|")) { if (last.argv.isEmpty()) throw new SyntaxError(); stages.add(new Stage()); }
            else if (w.equals("<") || w.equals(">")) {
                if (i + 1 == words.length) throw new SyntaxError();
                if (w.equals("<")) last.input = words[++i]; else last.output = words[++i];
            } else last.argv.add(w);
        }
        if (stages.get(stages.size() - 1).argv.isEmpty() && stages.size() > 1) throw new SyntaxError();
        stages.removeIf(s -> s.argv.isEmpty());
        return new Job(stages, background);
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        File cwd = new File(System.getProperty("user.dir"));      // the JVM can't chdir, so the shell tracks it
        List<List<Process>> background = new ArrayList<>();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while (true) {
            background.removeIf(job -> {
                boolean done = job.stream().noneMatch(Process::isAlive);
                if (done) System.out.println("[background job done]");
                return done;
            });
            if ((line = in.readLine()) == null) break;
            System.out.println("msh> " + line);
            Job job;
            try { job = parse(line); } catch (SyntaxError e) { System.err.println("msh: syntax error"); continue; }
            if (job.stages().isEmpty()) continue;
            List<String> argv = job.stages().get(0).argv;
            if (argv.get(0).equals("exit")) break;
            if (argv.get(0).equals("cd")) {
                File to = new File(argv.size() > 1 ? argv.get(1) : System.getProperty("user.home"));
                cwd = to.isAbsolute() ? to : new File(cwd, to.getPath());
                continue;
            }
            List<ProcessBuilder> builders = new ArrayList<>();
            for (Stage s : job.stages()) {
                ProcessBuilder pb = new ProcessBuilder(s.argv).directory(cwd).redirectError(Redirect.INHERIT);
                if (s.input != null) pb.redirectInput(new File(cwd, s.input));
                if (s.output != null) pb.redirectOutput(new File(cwd, s.output));
                builders.add(pb);
            }
            if (job.stages().get(job.stages().size() - 1).output == null)
                builders.get(builders.size() - 1).redirectOutput(Redirect.INHERIT);
            try {
                List<Process> procs = ProcessBuilder.startPipeline(builders);
                if (job.background()) { background.add(procs); System.out.println("[background pipeline of " + procs.size() + "]"); continue; }
                int code = 0;
                for (Process p : procs) code = p.waitFor();
                if (code != 0) System.out.println("[exit " + code + "]");
            } catch (IOException e) {
                System.err.println("msh: " + argv.get(0) + ": " + e.getMessage());
            }
        }
        for (List<Process> job : background) for (Process p : job) p.waitFor();
        System.out.println("bye");
    }
}
