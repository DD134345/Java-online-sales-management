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
 */
public class DBConnection {

    public static final String SETTINGS_FILE = "db.properties";

    private static final Properties settings = new Properties();
    private static boolean testMode = false;

    static {
        loadSettings();
    }

    private DBConnection() {
        // only static methods, no objects
    }

    /** Reads db.properties. If there is no file, the default values below are used. */
    private static void loadSettings() {
        settings.setProperty("db.url", "jdbc:postgresql://localhost:5432/freshlink");
        settings.setProperty("db.test.url", "jdbc:postgresql://localhost:5432/freshlink_test");
        settings.setProperty("db.user", "postgres");
        settings.setProperty("db.password", "");

        File file = new File(SETTINGS_FILE);
        try {
            if (file.exists()) {
                try (FileInputStream in = new FileInputStream(file)) {
                    settings.load(in);
                }
            } else {
                try (InputStream in = DBConnection.class.getResourceAsStream("/" + SETTINGS_FILE)) {
                    if (in != null) {
                        settings.load(in);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Cannot read " + SETTINGS_FILE + ": " + e.getMessage());
        }
        // db.test.user / db.test.password are optional: use the normal ones when missing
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

    /** Opens a new connection. The caller must close it (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        String prefix = testMode ? "db.test." : "db.";
        return DriverManager.getConnection(settings.getProperty(prefix + "url"),
                settings.getProperty(prefix + "user"),
                settings.getProperty(prefix + "password"));
    }

    public static String getUrl() {
        return settings.getProperty(testMode ? "db.test.url" : "db.url");
    }

    public static String getUser() {
        return settings.getProperty(testMode ? "db.test.user" : "db.user");
    }

    /** Changes the settings and writes them to db.properties in the current folder. */
    public static void saveSettings(String url, String user, String password) throws IOException {
        settings.setProperty("db.url", url);
        settings.setProperty("db.user", user);
        settings.setProperty("db.password", password);
        settings.setProperty("db.test.user", user);
        settings.setProperty("db.test.password", password);
        try (FileOutputStream out = new FileOutputStream(SETTINGS_FILE)) {
            settings.store(out, "FreshLink database settings");
        }
    }
}
