package freshlink.database.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * An order. total = subtotal - discount + shippingFee.
 * The receiver and the address are copied into the order, so old orders do not change
 * when the customer edits an address.
 */
public class Order {

    private int orderId;
    private int userId;
    private String receiverName;
    private String receiverPhone;
    private String deliveryAddress;
    private LocalDate deliveryDate;
    private String deliverySlot;
    private Integer voucherId;
    private long subtotal;
    private long discount;
    private long shippingFee;
    private long total;
    private PaymentMethod paymentMethod;
    private String paymentStatus;
    private OrderStatus status;
    private String note;
    private Integer shipperId;
    private LocalDateTime createdAt;

    /** A new order made at checkout (not saved yet). */
    public Order(int userId, String receiverName, String receiverPhone, String deliveryAddress,
                 LocalDate deliveryDate, String deliverySlot, PaymentMethod paymentMethod, String note) {
        this(0, userId, receiverName, receiverPhone, deliveryAddress, deliveryDate, deliverySlot, null,
                0, 0, 0, 0, paymentMethod, "UNPAID", OrderStatus.PENDING, note, null, null);
    }

    /** An order read from the database. */
    public Order(int orderId, int userId, String receiverName, String receiverPhone, String deliveryAddress,
                 LocalDate deliveryDate, String deliverySlot, Integer voucherId, long subtotal, long discount,
                 long shippingFee, long total, PaymentMethod paymentMethod, String paymentStatus,
                 OrderStatus status, String note, Integer shipperId, LocalDateTime createdAt) {
        this.orderId = orderId;
        this.userId = userId;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.deliveryAddress = deliveryAddress;
        this.deliveryDate = deliveryDate;
        this.deliverySlot = deliverySlot;
        this.voucherId = voucherId;
        this.subtotal = subtotal;
        this.discount = discount;
        this.shippingFee = shippingFee;
        this.total = total;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.status = status;
        this.note = note;
        this.shipperId = shipperId;
        this.createdAt = createdAt;
    }

    /** Sets the money of a new order; the total is always calculated, never typed in. */
    public void setAmounts(long subtotal, long discount, long shippingFee) {
        this.subtotal = subtotal;
        this.discount = discount;
        this.shippingFee = shippingFee;
        this.total = subtotal - discount + shippingFee;
    }

    /** Order number shown to customers, e.g. "FL000012". */
    public String getOrderCode() {
        return String.format("FL%06d", orderId);
    }

    public int getOrderId() { return orderId; }
    public int getUserId() { return userId; }
    public String getReceiverName() { return receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public String getDeliverySlot() { return deliverySlot; }
    public Integer getVoucherId() { return voucherId; }
    public long getSubtotal() { return subtotal; }
    public long getDiscount() { return discount; }
    public long getShippingFee() { return shippingFee; }
    public long getTotal() { return total; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public OrderStatus getStatus() { return status; }
    public String getNote() { return note; }
    public Integer getShipperId() { return shipperId; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setVoucherId(Integer voucherId) { this.voucherId = voucherId; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
}
