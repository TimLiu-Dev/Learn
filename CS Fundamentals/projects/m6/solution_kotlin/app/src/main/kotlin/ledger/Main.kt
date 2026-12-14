package ledger

import java.nio.file.Path
import kotlin.system.exitProcess

/** `ledger --port P --db path.db`: migrate the database, then serve the JSON API on 127.0.0.1:P. */
fun main(args: Array<String>) {
    if (args.size % 2 != 0) usage("options come in pairs")
    val options = args.toList().chunked(2).associate { (k, v) -> k to v }
    options.keys.firstOrNull { it !in setOf("--port", "--db") }?.let { usage("unknown option $it") }
    val port = options["--port"]?.toIntOrNull() ?: usage("--port <number> is required")
    val dbFile = options["--db"]?.let { Path.of(it) } ?: usage("--db <file> is required")

    val db = Db(dbFile)
    val applied = Migrations.migrate(db)
    println("migrations applied now: ${if (applied.isEmpty()) "none (schema up to date)" else applied}")

    val api = Api(Ledger(db), port)
    api.start()
    Runtime.getRuntime().addShutdownHook(Thread(api::stop))      // SIGTERM: finish in-flight requests
    println("ledger listening on http://127.0.0.1:${api.port} (db: $dbFile)")
}

private fun usage(problem: String): Nothing {
    System.err.println("ledger: $problem")
    System.err.println("usage: ledger --port <port> --db <file.db>")
    exitProcess(2)
}
