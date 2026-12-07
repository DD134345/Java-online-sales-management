package freshlink.database.model;

/**
 * How the customer pays. Online methods are paid at checkout (simulated), COD when the goods arrive.
 *
 * Database tier (tier 3). The constant name (e.g. "MOMO") is stored in the column
 * orders.payment_method and read back with PaymentMethod.valueOf(...) in OrderDAO.
 * Used by the checkout window (combo box of payment methods) and by OrderController / ShipperController:
 * an online order is marked PAID at checkout, a COD order becomes PAID when the shipper delivers it.
 *
 * Java concepts shown: enum with two final fields, a constructor, getters and an overridden toString().
 */
public enum PaymentMethod {
    COD("Tiền mặt khi nhận hàng (COD)", false), // cash on delivery
    BANK_CARD("Thẻ ngân hàng", true),          // bank card
    MOMO("Ví MoMo", true),                     // MoMo e-wallet
    ZALOPAY("Ví ZaloPay", true);               // ZaloPay e-wallet

    private final String label;    // text shown on screen
    private final boolean online;  // true = paid at checkout, false = paid to the shipper

    /**
     * Enum constructor, runs once for each constant above.
     *
     * @param label  Vietnamese name shown on screen
     * @param online true if the payment happens online at checkout
     */
    PaymentMethod(String label, boolean online) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.label = label;
        this.online = online;
    }

    /** @return the Vietnamese name */
    public String getLabel() {
        return label;
    }

    /** @return true for bank card / MoMo / ZaloPay, false for cash on delivery */
    public boolean isOnline() {
        return online;
    }

    /** @return the label, so a JComboBox shows the Vietnamese name instead of "BANK_CARD" */
    @Override
    public String toString() {
        return label;
    }
}
