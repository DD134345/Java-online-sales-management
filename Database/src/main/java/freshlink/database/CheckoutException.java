package freshlink.database;

/**
 * Our own exception (Lecture 6): an order cannot be saved because a product does not have
 * enough stock any more, or the voucher has no uses left. The message can be shown to the user.
 *
 * Database tier (tier 3).
 * Thrown by: OrderDAO.placeOrder(...) while it saves an order inside a transaction.
 * Caught by: OrderController (Controller tier), which turns it into a message for the checkout window.
 *
 * Java concepts shown:
 * - custom exception: we make a new exception type by inheriting from Exception;
 * - checked exception: because it extends Exception (not RuntimeException), every caller
 *   must either catch it or declare "throws CheckoutException" - the compiler checks this.
 */
public class CheckoutException extends Exception {

    /**
     * Creates the exception with a message for the user.
     *
     * @param message the reason, e.g. which product is out of stock (in Vietnamese, shown on screen)
     */
    public CheckoutException(String message) {
        // pass the message to the constructor of Exception, so getMessage() returns it later
        super(message);
    }
}
