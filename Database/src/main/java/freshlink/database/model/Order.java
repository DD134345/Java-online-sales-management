package freshlink.database.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * An order. total = subtotal - discount + shippingFee.
 * The receiver and the address are copied into the order, so old orders do not change
 * when the customer edits an address.
 *
 * Database tier (tier 3), model class. One Order object = one row of the table orders.
 * The products of the order are separate OrderItem objects (table order_items) and the delivery
 * timeline is a list of OrderTracking objects (table order_tracking).
 * Created by OrderController at checkout and saved by OrderDAO.placeOrder(...); read back by
 * OrderDAO for "My orders", the admin order screen and the shipper screen.
 *
 * OOP concepts shown:
 * - constructor overloading: one constructor for a new order, one for an order read from the database;
 * - constructor chaining with this(...): the short constructor calls the long one with default values;
 * - enums as field types (PaymentMethod, OrderStatus) instead of free text, so wrong values are impossible;
 * - encapsulation: the total cannot be set directly, only calculated in setAmounts().
 */
public class Order {

    private int orderId;             // primary key orders.order_id (0 until the order is saved)
    private int userId;              // the customer who ordered
    private String receiverName;     // copied from the chosen address
    private String receiverPhone;    // copied from the chosen address
    private String deliveryAddress;  // full address text, copied from the chosen address
    private LocalDate deliveryDate;  // day of delivery chosen at checkout
    private String deliverySlot;     // time slot chosen at checkout, e.g. "08:00-10:00"
    private Integer voucherId;       // voucher used, or null (Integer so it can be null)
    private long subtotal;           // sum of all order lines in VND
    private long discount;           // voucher discount in VND
    private long shippingFee;        // delivery fee in VND
    private long total;              // subtotal - discount + shippingFee
    private PaymentMethod paymentMethod; // COD, bank card, MoMo or ZaloPay
    private String paymentStatus;    // "UNPAID", "PAID" or "REFUNDED"
    private OrderStatus status;      // current step (PENDING, CONFIRMED, ...)
    private String note;             // note from the customer, may be null
    private Integer shipperId;       // shipper assigned by the admin, or null
    private LocalDateTime createdAt; // when the order was placed (set by the database)

    /**
     * A new order made at checkout (not saved yet).
     * Calls the long constructor with: id 0, no voucher, amounts 0 (set later with setAmounts),
     * payment status "UNPAID", status PENDING, no shipper, no creation time yet.
     *
     * @param userId          the customer
     * @param receiverName    receiver name
     * @param receiverPhone   receiver phone
     * @param deliveryAddress full delivery address
     * @param deliveryDate    delivery day
     * @param deliverySlot    delivery time slot
     * @param paymentMethod   how the customer pays
     * @param note            note for the shop (may be null)
     */
    public Order(int userId, String receiverName, String receiverPhone, String deliveryAddress,
                 LocalDate deliveryDate, String deliverySlot, PaymentMethod paymentMethod, String note) {
        this(0, userId, receiverName, receiverPhone, deliveryAddress, deliveryDate, deliverySlot, null,
                0, 0, 0, 0, paymentMethod, "UNPAID", OrderStatus.PENDING, note, null, null);
    }

    /**
     * An order read from the database. Every parameter is one column of the table orders
     * (see the field comments above for the meaning).
     */
    public Order(int orderId, int userId, String receiverName, String receiverPhone, String deliveryAddress,
                 LocalDate deliveryDate, String deliverySlot, Integer voucherId, long subtotal, long discount,
                 long shippingFee, long total, PaymentMethod paymentMethod, String paymentStatus,
                 OrderStatus status, String note, Integer shipperId, LocalDateTime createdAt) {
        // copy the parameters into the private fields (this. = the field of this object)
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

    /**
     * Sets the money of a new order; the total is always calculated, never typed in.
     *
     * @param subtotal    sum of the order lines in VND
     * @param discount    voucher discount in VND
     * @param shippingFee delivery fee in VND
     */
    public void setAmounts(long subtotal, long discount, long shippingFee) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.subtotal = subtotal;
        this.discount = discount;
        this.shippingFee = shippingFee;
        // the one formula for the total, so it can never be inconsistent with the parts
        this.total = subtotal - discount + shippingFee;
    }

    /** Order number shown to customers, e.g. "FL000012". */
    public String getOrderCode() {
        // %06d = the id with leading zeros to 6 digits
        return String.format("FL%06d", orderId);
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns orderId: primary key orders.order_id (0 until the order is saved). */
    public int getOrderId() { return orderId; }
    /** Getter: returns userId: the customer who ordered. */
    public int getUserId() { return userId; }
    /** Getter: returns receiverName: copied from the chosen address. */
    public String getReceiverName() { return receiverName; }
    /** Getter: returns receiverPhone: copied from the chosen address. */
    public String getReceiverPhone() { return receiverPhone; }
    /** Getter: returns deliveryAddress: full address text, copied from the chosen address. */
    public String getDeliveryAddress() { return deliveryAddress; }
    /** Getter: returns deliveryDate: day of delivery chosen at checkout. */
    public LocalDate getDeliveryDate() { return deliveryDate; }
    /** Getter: returns deliverySlot: time slot chosen at checkout, e.g. "08:00-10:00". */
    public String getDeliverySlot() { return deliverySlot; }
    /** Getter: returns voucherId: voucher used, or null (Integer so it can be null). */
    public Integer getVoucherId() { return voucherId; }
    /** Getter: returns subtotal: sum of all order lines in VND. */
    public long getSubtotal() { return subtotal; }
    /** Getter: returns discount: voucher discount in VND. */
    public long getDiscount() { return discount; }
    /** Getter: returns shippingFee: delivery fee in VND. */
    public long getShippingFee() { return shippingFee; }
    /** Getter: returns total: subtotal - discount + shippingFee. */
    public long getTotal() { return total; }
    /** Getter: returns paymentMethod: COD, bank card, MoMo or ZaloPay. */
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    /** Getter: returns paymentStatus: "UNPAID", "PAID" or "REFUNDED". */
    public String getPaymentStatus() { return paymentStatus; }
    /** Getter: returns status: current step (PENDING, CONFIRMED, ...). */
    public OrderStatus getStatus() { return status; }
    /** Getter: returns note: note from the customer, may be null. */
    public String getNote() { return note; }
    /** Getter: returns shipperId: shipper assigned by the admin, or null. */
    public Integer getShipperId() { return shipperId; }
    /** Getter: returns createdAt: when the order was placed (set by the database). */
    public LocalDateTime getCreatedAt() { return createdAt; }

    // ---- Setters: only what the checkout needs to change before the order is saved ----
    /** Setter: changes voucherId: voucher used, or null (Integer so it can be null). */
    public void setVoucherId(Integer voucherId) { this.voucherId = voucherId; }
    /** Setter: changes paymentStatus: "UNPAID", "PAID" or "REFUNDED". */
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
}
