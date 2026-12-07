package freshlink.controller;

import freshlink.database.DBConnection;
import freshlink.database.DBSetup;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Used when the program starts: checks the database connection and creates the tables if needed.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Called by: App (the main class of the UI) when the program starts, and by DatabaseDialog
 * (the "database settings" window).
 * Calls: DBConnection (open a connection, read/save db.properties) and DBSetup (run schema.sql
 * and seed.sql) of the Database tier.
 *
 * Why this class exists: the GUI must not open the database itself (3-tier rule, checked by
 * TierRuleTest). So even the setup window goes through the Controller tier.
 */
public class SetupController {

    /**
     * Tries to open a connection with the current settings.
     *
     * @return null if the database can be reached, otherwise the error message
     */
    public String testConnection() {
        // try-with-resources: the connection is opened only to test it and is closed automatically
        try (Connection conn = DBConnection.getConnection()) {
            return null;   // no exception: the database answered
        } catch (SQLException e) {
            // wrong password, server not running, database missing, ...: give the reason to the window
            return e.getMessage();
        }
    }

    /**
     * True if the tables of FreshLink exist.
     *
     * @return true if the tables of this version exist (DBSetup.isReady() looks for the newest column)
     * @throws ShopException when the database cannot be reached
     */
    public boolean isDatabaseReady() throws ShopException {
        try {
            return DBSetup.isReady();
        } catch (SQLException e) {
            // turn the technical SQLException into our ShopException for the GUI
            throw ShopException.database(e);
        }
    }

    /**
     * Creates all tables and loads the sample data (deletes the old data!).
     * Called by the "Tạo dữ liệu mẫu" (= "create sample data") button.
     *
     * @throws ShopException when the SQL cannot run or the SQL files cannot be read
     */
    public void createSampleDatabase() throws ShopException {
        try {
            // runs schema.sql (DROP + CREATE TABLE) and then seed.sql (INSERT sample rows)
            DBSetup.run();
        } catch (SQLException | IOException e) {
            // multi-catch: one block for both exception types
            // "Không tạo được dữ liệu" = "could not create the data"
            throw new ShopException("Không tạo được dữ liệu: " + e.getMessage(), e);
        }
    }

    /** @return the JDBC address of the database now in use (shown in the settings window) */
    public String getUrl() {
        return DBConnection.getUrl();
    }

    /** @return the PostgreSQL user name now in use (shown in the settings window) */
    public String getUser() {
        return DBConnection.getUser();
    }

    /**
     * Saves new settings into db.properties (next to the program).
     *
     * @param url      JDBC address, e.g. jdbc:postgresql://localhost:5432/freshlink
     * @param user     PostgreSQL user name
     * @param password PostgreSQL password
     * @throws ShopException when the address is not a PostgreSQL JDBC address, or the file cannot be written
     */
    public void saveSettings(String url, String user, String password) throws ShopException {
        // validation: only PostgreSQL is supported
        // "Địa chỉ phải bắt đầu bằng ..." = "the address must start with ..."
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new ShopException("Địa chỉ phải bắt đầu bằng jdbc:postgresql://");
        }
        try {
            // spaces typed by mistake are removed from the address and the user name (not from the password)
            DBConnection.saveSettings(url.trim(), user.trim(), password);
        } catch (IOException e) {
            // "Không lưu được tệp" = "could not save the file"
            throw new ShopException("Không lưu được tệp db.properties: " + e.getMessage(), e);
        }
    }
}
