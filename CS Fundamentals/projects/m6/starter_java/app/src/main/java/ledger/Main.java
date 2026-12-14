package ledger;

import java.nio.file.Path;

/**
 * {@code ledger --port P --db path.db}: migrate the database, then serve the JSON API on 127.0.0.1:P.
 * The argument parsing is done for you. Everything else is yours: read the spec on the project page.
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) throws Exception {
        Integer port = null;
        Path dbFile = null;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--port" -> port = Integer.parseInt(args[i + 1]);
                case "--db" -> dbFile = Path.of(args[i + 1]);
                default -> usage("unknown option " + args[i]);
            }
        }
        if (port == null || dbFile == null || args.length % 2 != 0) usage("both --port and --db are required");

        Migrations.migrate(dbFile);
        // TODO M1: start a com.sun.net.httpserver.HttpServer on 127.0.0.1:port (virtual-thread executor, L28)
        //          with GET /health, POST /accounts and GET /accounts/{id}. Then M2..M6 add the rest.
        throw new UnsupportedOperationException("TODO M1: start the HTTP server on 127.0.0.1:" + port);
    }

    private static void usage(String problem) {
        System.err.println("ledger: " + problem);
        System.err.println("usage: ledger --port <port> --db <file.db>");
        System.exit(2);
    }
}
