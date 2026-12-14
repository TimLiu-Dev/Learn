import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.SQLException

fun main() {
    val migrations = Migrator.load(Path.of("db")).filter { it.version <= 3 } + Migrator.load(Path.of("ex/check"))
    DriverManager.getConnection("jdbc:sqlite:${Files.createTempFile("check", ".db")}").use { c ->
        c.createStatement().use { it.execute("PRAGMA foreign_keys = ON") }
        Migrator.migrate(c, migrations.take(3))
        c.createStatement().use { st ->
            st.executeUpdate("INSERT INTO members (name, email) VALUES ('Ada', 'ada@example.org'), ('Grace', 'grace.example.org')")
            st.executeUpdate("INSERT INTO loans (member_id, book) VALUES (1, 'Kindred'), (2, 'Small Gods')")
        }
        try {
            Migrator.migrate(c, migrations)
        } catch (e: MigrationException) {
            println("first try: ${e.message}")
        }
        c.createStatement().use { it.executeUpdate("UPDATE members SET email = 'grace@example.org' WHERE id = 2") }
        println("second try: applied " + Migrator.migrate(c, migrations).map { "V${it.version}" })
        c.createStatement().use { st ->
            st.executeQuery("SELECT count(*) FROM loans JOIN members ON members.id = loans.member_id").use {
                it.next(); println("loans still joined to their members: ${it.getInt(1)}")
            }
            try {
                st.executeUpdate("INSERT INTO members (name, email) VALUES ('Linus', 'linus')")
            } catch (e: SQLException) {
                println("a bad email now: ${e.message}")
            }
        }
    }
}
