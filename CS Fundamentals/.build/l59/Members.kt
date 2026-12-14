import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.sql.Connection
import java.sql.DriverManager
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

// The members service. One build, three releases: the argument picks which SQL it speaks,
// standing in for three builds you would really deploy one after another.
//   v1: name only    v2: writes both, reads full_name with a fallback    v3: full_name only
fun main(args: Array<String>) {
    val (dbFile, release) = args
    val url = "jdbc:sqlite:$dbFile?busy_timeout=5000"
    val draining = AtomicBoolean(false)
    val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 100)
    server.executor = Executors.newVirtualThreadPerTaskExecutor()

    server.createContext("/live") { send(it, 200, "alive") }
    server.createContext("/ready") { if (draining.get()) send(it, 503, "draining") else send(it, 200, release) }
    server.createContext("/members") { ex ->
        try {
            DriverManager.getConnection(url).use { c ->
                if (ex.requestMethod == "POST") {
                    val q = query(ex)
                    val sql = when (release) {
                        "v1" -> "INSERT INTO members (name, email) VALUES (?, ?)"
                        "v2" -> "INSERT INTO members (name, full_name, email) VALUES (?1, ?1, ?2)"
                        else -> "INSERT INTO members (full_name, email) VALUES (?, ?)"
                    }
                    c.prepareStatement(sql).use { ps ->
                        ps.setString(1, q.getValue("name")); ps.setString(2, q.getValue("email")); ps.executeUpdate()
                    }
                    send(ex, 201, lastId(c).toString())
                } else {
                    val id = ex.requestURI.path.substringAfterLast('/').toLong()
                    val column = when (release) { "v1" -> "name"; "v2" -> "COALESCE(full_name, name)"; else -> "full_name" }
                    c.prepareStatement("SELECT $column FROM members WHERE id = ?").use { ps ->
                        ps.setLong(1, id)
                        ps.executeQuery().use { rs -> if (rs.next()) send(ex, 200, rs.getString(1) ?: "") else send(ex, 404, "") }
                    }
                }
            }
        } catch (e: Exception) {
            send(ex, 500, e.message ?: e.toString())
        }
    }
    server.start()
    println("PORT ${server.address.port}")

    Runtime.getRuntime().addShutdownHook(Thread {
        draining.set(true)              // 1. readiness off: the balancer stops sending new requests
        Thread.sleep(600)               // 2. wait longer than its health-check interval (200 ms)
        server.stop(5)                  // 3. drain what's in flight, then stop
    })
}

fun send(ex: HttpExchange, status: Int, body: String) = ex.use {
    val bytes = body.toByteArray()
    ex.sendResponseHeaders(status, bytes.size.toLong())
    ex.responseBody.write(bytes)
}

fun query(ex: HttpExchange): Map<String, String> =
    ex.requestURI.rawQuery.split('&').associate { kv ->
        val (k, v) = kv.split('=', limit = 2)
        k to URLDecoder.decode(v, Charsets.UTF_8)
    }

fun lastId(c: Connection): Long = c.createStatement().use { st ->
    st.executeQuery("SELECT last_insert_rowid()").use { it.next(); it.getLong(1) }
}
