package freshlink.database;

/**
 * Our own exception (Lecture 6): an order cannot be saved because a product does not have
 * enough stock any more, or the voucher has no uses left. The message can be shown to the user.
 */
public class CheckoutException extends Exception {

    public CheckoutException(String message) {
        super(message);
    }
}
