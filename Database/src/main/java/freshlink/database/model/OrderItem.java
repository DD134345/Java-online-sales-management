package freshlink.database.model;

/**
 * One product in an order. The name and the price are saved at checkout time.
 * So an old order still shows the price the customer really paid, even if the product
 * price changes later.
 *
 * Database tier (tier 3), model class. One object = one row of the table order_items.
 * Made from the cart lines at checkout (OrderController), saved and read by OrderDAO,
 * shown in the order detail screen and on the receipt.
 *
 * OOP concepts shown: constructor overloading and chaining (this(...)), encapsulation.
 */
public class OrderItem {

    private int orderItemId;    // primary key order_items.order_item_id (0 before saving)
    private int orderId;        // the order this line belongs to (0 before saving)
    private int productId;      // which product was bought
    private String productName; // product name at checkout time
    private long unitPrice;     // price of one unit at checkout time, in VND
    private int quantity;       // number of units

    /**
     * An order line read from the database (all columns of order_items).
     *
     * @param orderItemId primary key
     * @param orderId     order id
     * @param productId   product id
     * @param productName product name saved at checkout
     * @param unitPrice   unit price saved at checkout
     * @param quantity    quantity
     */
    public OrderItem(int orderItemId, int orderId, int productId, String productName, long unitPrice, int quantity) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /**
     * A new line of an order made from a cart line.
     * The ids are 0 because the order is not saved yet; the price is the current cart price.
     *
     * @param cartItem the cart line to copy
     */
    public OrderItem(CartItem cartItem) {
        this(0, 0, cartItem.getProductId(), cartItem.getProductName(), cartItem.getPrice(), cartItem.getQuantity());
    }

    /** @return unit price x quantity, in VND */
    public long getLineTotal() {
        return unitPrice * quantity;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns orderItemId: primary key order_items.order_item_id (0 before saving). */
    public int getOrderItemId() { return orderItemId; }
    /** Getter: returns orderId: the order this line belongs to (0 before saving). */
    public int getOrderId() { return orderId; }
    /** Getter: returns productId: which product was bought. */
    public int getProductId() { return productId; }
    /** Getter: returns productName: product name at checkout time. */
    public String getProductName() { return productName; }
    /** Getter: returns unitPrice: price of one unit at checkout time, in VND. */
    public long getUnitPrice() { return unitPrice; }
    /** Getter: returns quantity: number of units. */
    public int getQuantity() { return quantity; }
}
