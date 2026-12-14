package ledger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The project's tiny migration convention (L59 goes deeper): numbered SQL files on the classpath under
 * {@code migrations/}, and a {@code schema_version} table that records which ones have run. Each file runs
 * in its own transaction together with its {@code schema_version} row, so a crash mid-migration leaves
 * the database at the previous version, never half-migrated.
 */
final class Migrations {
    /** In order. Add a file here and under resources/migrations/; never edit one that has shipped. */
    static final List<String> FILES = List.of("001_init.sql", "002_add_transfer_memo.sql");

    record Applied(int version, String name) {}

    private Migrations() {}

    /** Applies every migration newer than the database's version; returns the names it applied now. */
    static List<String> migrate(Db db) throws SQLException {
        List<String> appliedNow = new ArrayList<>();
        try (Connection c = db.open()) {
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE IF NOT EXISTS schema_version ("
                    + "version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL) STRICT");
            }
            for (String file : FILES) {
                int version = Integer.parseInt(file.substring(0, 3));
                String name = file.substring(0, file.length() - ".sql".length());
                c.setAutoCommit(false);                           // BEGIN IMMEDIATE: one migrator at a time
                try {
                    {                                             // BUG: never asks schema_version
                        try (Statement s = c.createStatement()) {
                            s.executeUpdate(load(file));
                        }
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT OR REPLACE INTO schema_version (version, name, applied_at) VALUES (?, ?, ?)")) {
                            ps.setInt(1, version);
                            ps.setString(2, name);
                            ps.setString(3, Instant.now().toString());
                            ps.executeUpdate();
                        }
                        appliedNow.add(name);
                    }
                    c.commit();
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                }
                c.setAutoCommit(true);
            }
        }
        return appliedNow;
    }

    static List<Applied> applied(Connection c) throws SQLException {
        List<Applied> out = new ArrayList<>();
        try (Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT version, name FROM schema_version ORDER BY version")) {
            while (r.next()) out.add(new Applied(r.getInt(1), r.getString(2)));
        }
        return out;
    }

    private static boolean isApplied(Connection c, int version) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM schema_version WHERE version = ?")) {
            ps.setInt(1, version);
            try (ResultSet r = ps.executeQuery()) {
                return r.next();
            }
        }
    }

    private static String load(String file) {
        try (InputStream in = Migrations.class.getResourceAsStream("/migrations/" + file)) {
            if (in == null) throw new IllegalStateException("missing resource migrations/" + file);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
