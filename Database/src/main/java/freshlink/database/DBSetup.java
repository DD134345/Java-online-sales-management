package freshlink.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates all tables (schema.sql) and fills them with sample data (seed.sql).
 * Run:  mvn -f Database/pom.xml compile exec:java                      (application database)
 *       mvn -f Database/pom.xml compile exec:java -Dexec.args="--test" (test database)
 * WARNING: this deletes all existing data.
 */
public class DBSetup {

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--test")) {
            DBConnection.useTestDatabase();
        }
        run();
        System.out.println("FreshLink database is ready: " + DBConnection.getUrl());
    }

    /** Drops and creates every table, then inserts the sample data. */
    public static void run() throws SQLException, IOException {
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(readFile("/schema.sql"));
            stmt.execute(readFile("/seed.sql"));
        }
    }

    /**
     * True if the tables of this version already exist (the application calls this when it starts).
     * The check looks for the newest column (orders.shipper_id), so an old version of the tables is "not ready".
     */
    public static boolean isReady() throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = 'public' AND table_name = 'orders' AND column_name = 'shipper_id'";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1) == 1;
        }
    }

    private static String readFile(String path) throws IOException {
        try (InputStream in = DBSetup.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException(path + " not found");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
