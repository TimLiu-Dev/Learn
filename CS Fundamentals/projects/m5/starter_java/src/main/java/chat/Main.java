package chat;

// M5 · Chat Server. The page has the spec; check/Check.java is the judge.
//   ./gradlew installDist
//   build/install/chat/bin/chat --tcp-port 7000 --http-port 8080 --users users.txt
//   java ../check/Check.java build/install/chat/bin/chat --stage 1
//
// Suggested classes as you go (one idea each): UserStore, Tokens, HttpApi, Frames, Protocol,
// Outbox, Room and Hub, Connection (one TCP client), ChatServer.

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        Options options;
        try {
            options = Options.parse(args);          // provided: the command line is not the interesting part
        } catch (UsageError e) {
            System.err.println("error: " + e.getMessage());
            System.err.println(Options.USAGE);
            System.exit(2);
            return;
        }
        throw new UnsupportedOperationException(
            "TODO Milestone 1: load " + options.usersFile() + " (exit 2 with 'error: …' if you can't), start the HTTP "
                + "server with POST /login, bind the TCP listener, register a shutdown hook, then print "
                + "'ready tcp=<port> http=<port>' with the real ports");
    }
}
