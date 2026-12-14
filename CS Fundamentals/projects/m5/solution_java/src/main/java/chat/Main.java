package chat;

import java.io.IOException;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        ChatServer server;
        try {
            Options options = Options.parse(args);
            server = new ChatServer(options, UserStore.load(options.usersFile()));
        } catch (UsageError e) {
            System.err.println("error: " + e.getMessage());
            System.err.println(Options.USAGE);
            System.exit(2);
            return;
        } catch (IOException e) {
            System.err.println("error: cannot listen: " + e.getMessage());
            System.exit(2);
            return;
        }
        // SIGTERM (and Ctrl+C) run shutdown hooks; the JVM then exits with 128 + 15 = 143.
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
        server.start();
        System.out.println("ready tcp=" + server.tcpPort() + " http=" + server.httpPort());
        System.out.flush();
    }
}
