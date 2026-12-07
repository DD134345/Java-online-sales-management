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
 *
 * Database tier (tier 3). Also called by SetupController when the user presses
 * "Tạo dữ liệu mẫu" ("Create sample data") in the database settings window, and by the
 * JUnit tests before every test so each test starts from the same data.
 *
 * Java concepts shown: a main method (the class can be run on its own), static methods,
 * try-with-resources for Connection / Statement / ResultSet / InputStream, reading a file
 * from the classpath with getResourceAsStream.
 */
public class DBSetup {

    /**
     * Entry point when the class is run from the command line (see the run commands above).
     *
     * @param args "--test" to set up the test database instead of the application database
     * @throws Exception any database or file error ends the program with a message
     */
    public static void main(String[] args) throws Exception {
        // optional argument: work on freshlink_test instead of freshlink
        if (args.length > 0 && args[0].equals("--test")) {
            DBConnection.useTestDatabase();
        }
        run();
        System.out.println("FreshLink database is ready: " + DBConnection.getUrl());
    }

    /**
     * Drops and creates every table, then inserts the sample data.
     *
     * @throws SQLException if a SQL command fails
     * @throws IOException  if schema.sql or seed.sql cannot be read
     */
    public static void run() throws SQLException, IOException {
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            // a plain Statement (not PreparedStatement) is fine here: the SQL comes from our own files,
            // never from the user. The PostgreSQL driver can run a whole file of commands in one execute().
            stmt.execute(readFile("/schema.sql"));   // DROP + CREATE all tables
            stmt.execute(readFile("/seed.sql"));     // INSERT the sample data
        }
    }

    /**
     * True if the tables of this version already exist (the application calls this when it starts).
     * The check looks for the newest column (orders.shipper_id), so an old version of the tables is "not ready".
     *
     * @return true if the database has the tables of this version
     * @throws SQLException if the database cannot be reached
     */
    public static boolean isReady() throws SQLException {
        // information_schema is the PostgreSQL catalogue that lists every table and column
        String sql = "SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = 'public' AND table_name = 'orders' AND column_name = 'shipper_id'";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            // COUNT(*) always returns exactly one row: 1 = the column exists, 0 = it does not
            rs.next();
            return rs.getInt(1) == 1;
        }
    }

    /**
     * Reads a text file that is packed inside the program (src/main/resources).
     *
     * @param path path on the classpath, e.g. "/schema.sql"
     * @return the whole file as one String (UTF-8, so Vietnamese letters are kept)
     * @throws IOException if the file is missing or cannot be read
     */
    private static String readFile(String path) throws IOException {
        try (InputStream in = DBSetup.class.getResourceAsStream(path)) {
            // getResourceAsStream returns null (no exception) when the file does not exist
            if (in == null) {
                throw new IOException(path + " not found");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
