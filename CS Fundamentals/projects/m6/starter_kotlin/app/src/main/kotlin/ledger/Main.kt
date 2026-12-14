package ledger

import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * `ledger --port P --db path.db`: migrate the database, then serve the JSON API on 127.0.0.1:P.
 * The argument parsing is done for you. Everything else is yours: read the spec on the project page.
 */
fun main(args: Array<String>) {
    if (args.size % 2 != 0) usage("options come in pairs")
    val options = args.toList().chunked(2).associate { (k, v) -> k to v }
    options.keys.firstOrNull { it !in setOf("--port", "--db") }?.let { usage("unknown option $it") }
    val port = options["--port"]?.toIntOrNull() ?: usage("--port <number> is required")
    val dbFile = options["--db"]?.let { Path.of(it) } ?: usage("--db <file> is required")

    Migrations.migrate(dbFile)
    // TODO M1: start a com.sun.net.httpserver.HttpServer on 127.0.0.1:port (virtual-thread executor, L28)
    //          with GET /health, POST /accounts and GET /accounts/{id}. Then M2..M6 add the rest.
    TODO("M1: start the HTTP server on 127.0.0.1:$port")
}

private fun usage(problem: String): Nothing {
    System.err.println("ledger: $problem")
    System.err.println("usage: ledger --port <port> --db <file.db>")
    exitProcess(2)
}
