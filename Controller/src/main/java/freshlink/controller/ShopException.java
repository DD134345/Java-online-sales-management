package freshlink.controller;

/**
 * Our own exception for the Controller tier (Lecture 6).
 * It is thrown when a business rule is broken (wrong password, empty cart, ...) or when the
 * database cannot be reached. Its message is written for the user, so the GUI can show it directly.
 */
public class ShopException extends Exception {

    public ShopException(String message) {
        super(message);
    }

    public ShopException(String message, Throwable cause) {
        super(message, cause);
    }

    /** The message for "the database does not answer". */
    public static ShopException database(Exception cause) {
        return new ShopException("Không kết nối được cơ sở dữ liệu: " + cause.getMessage(), cause);
    }
}
