import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class EmailCheck {
    public static void main(String[] args) throws Exception {
        List<Migrator.Migration> migrations = new ArrayList<>(Migrator.load(Path.of("db")).stream().filter(m -> m.version() <= 3).toList());
        migrations.addAll(Migrator.load(Path.of("ex/check")));
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + Files.createTempFile("check", ".db"));
             Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            Migrator.migrate(c, migrations.subList(0, 3));
            st.executeUpdate("INSERT INTO members (name, email) VALUES ('Ada', 'ada@example.org'), ('Grace', 'grace.example.org')");
            st.executeUpdate("INSERT INTO loans (member_id, book) VALUES (1, 'Kindred'), (2, 'Small Gods')");
            try {
                Migrator.migrate(c, migrations);
            } catch (Migrator.MigrationException e) {
                System.out.println("first try: " + e.getMessage());
            }
            st.executeUpdate("UPDATE members SET email = 'grace@example.org' WHERE id = 2");
            System.out.println("second try: applied " + Migrator.migrate(c, migrations).stream().map(m -> "V" + m.version()).toList());
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM loans JOIN members ON members.id = loans.member_id")) {
                rs.next();
                System.out.println("loans still joined to their members: " + rs.getInt(1));
            }
            try {
                st.executeUpdate("INSERT INTO members (name, email) VALUES ('Linus', 'linus')");
            } catch (SQLException e) {
                System.out.println("a bad email now: " + e.getMessage());
            }
        }
    }
}
