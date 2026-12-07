package freshlink.database.model;

/**
 * The steps of an order (Lecture 6: an enum with a field, a constructor and methods).
 * PENDING -> CONFIRMED -> PACKING -> SHIPPING -> DELIVERED, or CANCELLED before SHIPPING.
 *
 * Database tier (tier 3). The name of the constant (e.g. "SHIPPING") is stored in the columns
 * orders.status and order_tracking.status; OrderDAO turns it back into the enum with
 * OrderStatus.valueOf(...). The status rules here are used by OrderController,
 * AdminController and ShipperController to allow or refuse a status change.
 *
 * Java concepts shown:
 * - enum: a fixed set of objects, so an order can never have an unknown status;
 * - enum with a final field, a (private) constructor and methods;
 * - switch on an enum value;
 * - overriding toString() so Swing lists and tables show the Vietnamese label.
 * Keeping the rules in the enum means every tier uses the same state machine.
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),      // waiting for confirmation
    CONFIRMED("Đã xác nhận"),     // confirmed by the shop
    PACKING("Đang soạn hàng"),    // being packed
    SHIPPING("Đang giao"),        // on the way to the customer
    DELIVERED("Đã giao"),         // delivered
    CANCELLED("Đã hủy");          // cancelled

    // Vietnamese text shown on the screen (final: it never changes)
    private final String label;

    /**
     * Enum constructor (always private): runs once for each constant above.
     *
     * @param label text shown on screen
     */
    OrderStatus(String label) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.label = label;
    }

    /** @return the Vietnamese label of this status */
    public String getLabel() {
        return label;
    }

    /**
     * The next normal step, or null for DELIVERED and CANCELLED.
     *
     * @return the status that follows this one in the normal flow
     */
    public OrderStatus next() {
        switch (this) {
            case PENDING:   return CONFIRMED;
            case CONFIRMED: return PACKING;
            case PACKING:   return SHIPPING;
            case SHIPPING:  return DELIVERED;
            default:        return null;   // DELIVERED and CANCELLED are final states
        }
    }

    /** An order can be cancelled until it leaves the shop. */
    public boolean canCancel() {
        return this == PENDING || this == CONFIRMED || this == PACKING;
    }

    /**
     * True if an order may go from this status to the given one.
     * Only two moves are allowed: to the next step, or to CANCELLED while canCancel() is true.
     * So a status can never jump back or skip a step.
     *
     * @param newStatus the wanted status
     * @return true if the change is allowed
     */
    public boolean canChangeTo(OrderStatus newStatus) {
        // cancelling has its own rule
        if (newStatus == CANCELLED) {
            return canCancel();
        }
        // any other change must be exactly the next step
        return newStatus == next();
    }

    /** @return the Vietnamese label, so a JComboBox / JTable shows it instead of the constant name */
    @Override
    public String toString() {
        return label;
    }
}
