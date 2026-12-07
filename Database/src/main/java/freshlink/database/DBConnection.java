package freshlink.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens connections to the PostgreSQL database with JDBC (DriverManager).
 * The URL, user name and password are read from the file db.properties:
 * first from the folder where the program is started, otherwise from the classpath
 * (Database/src/main/resources/db.properties).
 *
 * Database tier (tier 3). Every DAO calls DBConnection.getConnection() to talk to PostgreSQL.
 * SetupController (Controller tier) uses it to test the connection and save new settings
 * from the database settings window. No other tier opens a connection.
 *
 * Java concepts shown:
 * - utility class: only static members and a private constructor, so no objects can be made;
 * - static initializer block: runs once, when the class is first used, and loads the settings;
 * - java.util.Properties: a key=value text file, so the password is not written in the Java code;
 * - try-with-resources: files are always closed, even when an exception happens;
 * - JDBC: DriverManager finds the PostgreSQL driver (from pom.xml) by the "jdbc:postgresql:" URL.
 *
 * Why a new connection per call: each DAO method opens a connection in try-with-resources and closes
 * it at the end. This is simple and safe for a small desktop app (no connection pool needed).
 */
public class DBConnection {

    /** Name of the settings file (it is in .gitignore so the password is never committed). */
    public static final String SETTINGS_FILE = "db.properties";

    // all settings in memory: db.url, db.user, db.password and the same keys with "db.test." for the tests
    private static final Properties settings = new Properties();
    // true while the JUnit tests run: then every connection goes to the test database freshlink_test
    private static boolean testMode = false;

    // static initializer: runs once when the class is loaded
    static {
        loadSettings();
    }

    /** Private constructor: this class has only static methods, so nobody may create an object. */
    private DBConnection() {
        // only static methods, no objects
    }

    /** Reads db.properties. If there is no file, the default values below are used. */
    private static void loadSettings() {
        // 1. default values (local PostgreSQL on port 5432, user postgres, empty password)
        settings.setProperty("db.url", "jdbc:postgresql://localhost:5432/freshlink");
        settings.setProperty("db.test.url", "jdbc:postgresql://localhost:5432/freshlink_test");
        settings.setProperty("db.user", "postgres");
        settings.setProperty("db.password", "");

        // 2. overwrite them with the values from the file, if a file exists
        File file = new File(SETTINGS_FILE);
        try {
            if (file.exists()) {
                // a db.properties in the folder where the program was started (saved by the settings window)
                try (FileInputStream in = new FileInputStream(file)) {
                    settings.load(in);
                }
            } else {
                // otherwise the copy inside the program (src/main/resources, on the classpath)
                try (InputStream in = DBConnection.class.getResourceAsStream("/" + SETTINGS_FILE)) {
                    if (in != null) {
                        settings.load(in);
                    }
                }
            }
        } catch (IOException e) {
            // the program still starts with the default values; the settings window lets the user fix it
            System.err.println("Cannot read " + SETTINGS_FILE + ": " + e.getMessage());
        }
        // 3. db.test.user / db.test.password are optional: use the normal ones when missing
        if (settings.getProperty("db.test.user") == null) {
            settings.setProperty("db.test.user", settings.getProperty("db.user"));
        }
        if (settings.getProperty("db.test.password") == null) {
            settings.setProperty("db.test.password", settings.getProperty("db.password"));
        }
    }

    /** Tests call this so that every DAO works on the test database freshlink_test. */
    public static void useTestDatabase() {
        testMode = true;
    }

    /**
     * Opens a new connection. The caller must close it (try-with-resources).
     *
     * @return an open JDBC connection to the application database (or the test database in test mode)
     * @throws SQLException if PostgreSQL cannot be reached or the password is wrong
     */
    public static Connection getConnection() throws SQLException {
        // choose the keys "db.url / db.user / db.password" or "db.test.url / ..." for the tests
        String prefix = testMode ? "db.test." : "db.";
        return DriverManager.getConnection(settings.getProperty(prefix + "url"),
                settings.getProperty(prefix + "user"),
                settings.getProperty(prefix + "password"));
    }

    /** @return the JDBC URL in use (shown in the database settings window) */
    public static String getUrl() {
        return settings.getProperty(testMode ? "db.test.url" : "db.url");
    }

    /** @return the database user name in use (shown in the database settings window) */
    public static String getUser() {
        return settings.getProperty(testMode ? "db.test.user" : "db.user");
    }

    /**
     * Changes the settings and writes them to db.properties in the current folder.
     * Called from the database settings window (through SetupController).
     *
     * @param url      JDBC URL, e.g. jdbc:postgresql://localhost:5432/freshlink
     * @param user     PostgreSQL user name
     * @param password PostgreSQL password
     * @throws IOException if the file cannot be written
     */
    public static void saveSettings(String url, String user, String password) throws IOException {
        // update the values in memory (used by the next getConnection call)
        settings.setProperty("db.url", url);
        settings.setProperty("db.user", user);
        settings.setProperty("db.password", password);
        settings.setProperty("db.test.user", user);
        settings.setProperty("db.test.password", password);
        // write them to the file, so they are still there the next time the program starts
        try (FileOutputStream out = new FileOutputStream(SETTINGS_FILE)) {
            settings.store(out, "FreshLink database settings");
        }
    }
}
