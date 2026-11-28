package freshlink.database.model;

import java.time.LocalDateTime;

/** One step of an order's delivery timeline. */
public class OrderTracking {

    private OrderStatus status;
    private String note;
    private LocalDateTime createdAt;

    public OrderTracking(OrderStatus status, String note, LocalDateTime createdAt) {
        this.status = status;
        this.note = note;
        this.createdAt = createdAt;
    }

    public OrderStatus getStatus() { return status; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
