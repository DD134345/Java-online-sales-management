package freshlink.database.model;

/** One product in a customer's cart, with its current price and stock. */
public class CartItem {

    private int productId;
    private String productName;
    private String unit;
    private long price;
    private int quantity;
    private int stock;
    private boolean voucherEligible;

    public CartItem(int productId, String productName, String unit, long price, int quantity,
                    int stock, boolean voucherEligible) {
        this.productId = productId;
        this.productName = productName;
        this.unit = unit;
        this.price = price;
        this.quantity = quantity;
        this.stock = stock;
        this.voucherEligible = voucherEligible;
    }

    public long getLineTotal() {
        return price * quantity;
    }

    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getUnit() { return unit; }
    public long getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public int getStock() { return stock; }
    public boolean isVoucherEligible() { return voucherEligible; }
}
