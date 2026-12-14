package ledger;

import java.nio.file.Path;
import java.util.List;

/** {@code ledger --port P --db path.db}: migrate the database, then serve the JSON API on 127.0.0.1:P. */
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

        Db db = new Db(dbFile);
        List<String> applied = Migrations.migrate(db);
        System.out.println("migrations applied now: " + (applied.isEmpty() ? "none (schema up to date)" : applied));

        Api api = new Api(new Ledger(db), port);
        api.start();
        Runtime.getRuntime().addShutdownHook(new Thread(api::stop));    // SIGTERM: finish in-flight requests
        System.out.println("ledger listening on http://127.0.0.1:" + api.port() + " (db: " + dbFile + ")");
    }

    private static void usage(String problem) {
        System.err.println("ledger: " + problem);
        System.err.println("usage: ledger --port <port> --db <file.db>");
        System.exit(2);
    }
}
