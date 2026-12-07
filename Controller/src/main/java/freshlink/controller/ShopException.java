package freshlink.controller;

/**
 * Our own exception for the Controller tier (Lecture 6).
 * It is thrown when a business rule is broken (wrong password, empty cart, ...) or when the
 * database cannot be reached. Its message is written for the user, so the GUI can show it directly.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Thrown by: every Controller class (AuthController, CartController, OrderController, ...).
 * Caught by: the Swing windows of the UI/UX tier, which show getMessage() in a message box.
 *
 * Why we need it: the Database tier throws SQLException (a technical error). The Controller
 * catches it and throws a ShopException instead, so the GUI only has to know ONE kind of error
 * and never sees JDBC classes. This keeps the tiers separate.
 *
 * Java concepts shown:
 * - custom exception: a new exception type made by inheriting from Exception;
 * - checked exception: it extends Exception (not RuntimeException), so the compiler forces every
 *   caller to catch it or to declare "throws ShopException";
 * - exception chaining: the second constructor keeps the original error as the "cause";
 * - static factory method: database(...) builds a ready-made exception.
 */
public class ShopException extends Exception {

    /**
     * Creates the exception for a broken business rule.
     *
     * @param message the message shown to the user (in Vietnamese)
     */
    public ShopException(String message) {
        // give the message to the constructor of Exception, so getMessage() returns it
        super(message);
    }

    /**
     * Creates the exception and keeps the original technical error (exception chaining).
     *
     * @param message the message shown to the user
     * @param cause   the original exception (e.g. an SQLException or IOException), kept for debugging
     */
    public ShopException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * The message for "the database does not answer".
     * Every Controller method uses it in its catch (SQLException e) block.
     *
     * @param cause the SQLException thrown by a DAO
     * @return a ShopException with a user-friendly message and the SQLException as cause
     */
    public static ShopException database(Exception cause) {
        // "Không kết nối được cơ sở dữ liệu" = "cannot connect to the database"
        return new ShopException("Không kết nối được cơ sở dữ liệu: " + cause.getMessage(), cause);
    }
}
