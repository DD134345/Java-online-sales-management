package freshlink.database.model;

/** One product in an order. The name and the price are saved at checkout time. */
public class OrderItem {

    private int orderItemId;
    private int orderId;
    private int productId;
    private String productName;
    private long unitPrice;
    private int quantity;

    public OrderItem(int orderItemId, int orderId, int productId, String productName, long unitPrice, int quantity) {
        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /** A new line of an order made from a cart line. */
    public OrderItem(CartItem cartItem) {
        this(0, 0, cartItem.getProductId(), cartItem.getProductName(), cartItem.getPrice(), cartItem.getQuantity());
    }

    public long getLineTotal() {
        return unitPrice * quantity;
    }

    public int getOrderItemId() { return orderItemId; }
    public int getOrderId() { return orderId; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public long getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
