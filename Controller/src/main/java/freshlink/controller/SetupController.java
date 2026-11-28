package freshlink.controller;

import freshlink.database.DBConnection;
import freshlink.database.DBSetup;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/** Used when the program starts: checks the database connection and creates the tables if needed. */
public class SetupController {

    /** null if the database can be reached, otherwise the error message. */
    public String testConnection() {
        try (Connection conn = DBConnection.getConnection()) {
            return null;
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    /** True if the tables of FreshLink exist. */
    public boolean isDatabaseReady() throws ShopException {
        try {
            return DBSetup.isReady();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Creates all tables and loads the sample data (deletes the old data!). */
    public void createSampleDatabase() throws ShopException {
        try {
            DBSetup.run();
        } catch (SQLException | IOException e) {
            throw new ShopException("Không tạo được dữ liệu: " + e.getMessage(), e);
        }
    }

    public String getUrl() {
        return DBConnection.getUrl();
    }

    public String getUser() {
        return DBConnection.getUser();
    }

    /** Saves new settings into db.properties (next to the program). */
    public void saveSettings(String url, String user, String password) throws ShopException {
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new ShopException("Địa chỉ phải bắt đầu bằng jdbc:postgresql://");
        }
        try {
            DBConnection.saveSettings(url.trim(), user.trim(), password);
        } catch (IOException e) {
            throw new ShopException("Không lưu được tệp db.properties: " + e.getMessage(), e);
        }
    }
}
