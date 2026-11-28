package freshlink.database.model;

/**
 * The steps of an order (Lecture 6: an enum with a field, a constructor and methods).
 * PENDING -> CONFIRMED -> PACKING -> SHIPPING -> DELIVERED, or CANCELLED before SHIPPING.
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PACKING("Đang soạn hàng"),
    SHIPPING("Đang giao"),
    DELIVERED("Đã giao"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** The next normal step, or null for DELIVERED and CANCELLED. */
    public OrderStatus next() {
        switch (this) {
            case PENDING:   return CONFIRMED;
            case CONFIRMED: return PACKING;
            case PACKING:   return SHIPPING;
            case SHIPPING:  return DELIVERED;
            default:        return null;
        }
    }

    /** An order can be cancelled until it leaves the shop. */
    public boolean canCancel() {
        return this == PENDING || this == CONFIRMED || this == PACKING;
    }

    /** True if an order may go from this status to the given one. */
    public boolean canChangeTo(OrderStatus newStatus) {
        if (newStatus == CANCELLED) {
            return canCancel();
        }
        return newStatus == next();
    }

    @Override
    public String toString() {
        return label;
    }
}
