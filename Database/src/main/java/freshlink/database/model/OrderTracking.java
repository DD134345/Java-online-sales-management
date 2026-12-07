package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * One step of an order's delivery timeline.
 *
 * Database tier (tier 3), model class. One object = one row of the table order_tracking.
 * OrderDAO writes a new row every time the status of an order changes (who/when/note), and reads
 * the list back for the "delivery timeline" shown to the customer in the order detail screen.
 *
 * OOP concept shown: encapsulation (private fields, getters only, so a history step cannot be changed).
 */
public class OrderTracking {

    private OrderStatus status;      // the status the order reached at this step
    private String note;             // extra text, e.g. the reason of a failed delivery (may be null)
    private LocalDateTime createdAt; // when this step happened

    /**
     * Creates one timeline step from a row of order_tracking.
     *
     * @param status    status reached
     * @param note      note (may be null)
     * @param createdAt time of the step
     */
    public OrderTracking(OrderStatus status, String note, LocalDateTime createdAt) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.status = status;
        this.note = note;
        this.createdAt = createdAt;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns status: the status the order reached at this step. */
    public OrderStatus getStatus() { return status; }
    /** Getter: returns note: extra text, e.g. the reason of a failed delivery (may be null). */
    public String getNote() { return note; }
    /** Getter: returns createdAt: when this step happened. */
    public LocalDateTime getCreatedAt() { return createdAt; }
}
