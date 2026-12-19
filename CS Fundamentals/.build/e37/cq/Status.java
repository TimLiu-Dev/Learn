public class Status {
    static int run(String script) throws Exception {
        return new ProcessBuilder("sh", "-c", script).start().waitFor();
    }

    public static void main(String[] args) throws Exception {
        int exited = run("exit 3");
        int killed = run("kill -INT $$");             // the child sends SIGINT (2) to itself
        System.out.println(exited + " " + killed);
    }
}
