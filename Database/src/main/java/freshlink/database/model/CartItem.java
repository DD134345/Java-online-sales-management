package freshlink.database.model;

/**
 * One product in a customer's cart, with its current price and stock.
 *
 * Database tier (tier 3), model class. CartDAO builds these objects by joining the table
 * cart_items with the table products, so each item already knows the product name, unit,
 * current price (sale price if there is one), stock and whether vouchers apply to it.
 * Used by CartController (totals, voucher discount) and OrderController (checkout).
 *
 * OOP concept shown: encapsulation - private fields, read only through getters (no setters,
 * the object is a read-only snapshot of the cart at the moment it was loaded).
 */
public class CartItem {

    private int productId;            // which product (products.product_id)
    private String productName;       // name, copied from products for display
    private String unit;              // how it is sold, e.g. "kg", "Khay 300g" (tray 300 g)
    private long price;               // price of one unit in VND (sale price if the product is on sale)
    private int quantity;             // how many units the customer wants
    private int stock;                // how many units are in stock now (to warn the customer)
    private boolean voucherEligible;  // false = clearance product, vouchers do not apply to it

    /**
     * Creates a cart line. All values come from one row of the CartDAO query.
     *
     * @param productId       product id
     * @param productName     product name
     * @param unit            selling unit
     * @param price           price of one unit in VND
     * @param quantity        quantity in the cart
     * @param stock           current stock of the product
     * @param voucherEligible true if a voucher can be used on this product
     */
    public CartItem(int productId, String productName, String unit, long price, int quantity,
                    int stock, boolean voucherEligible) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.productId = productId;
        this.productName = productName;
        this.unit = unit;
        this.price = price;
        this.quantity = quantity;
        this.stock = stock;
        this.voucherEligible = voucherEligible;
    }

    /** @return the money for this line: unit price x quantity (in VND) */
    public long getLineTotal() {
        return price * quantity;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns productId: which product (products.product_id). */
    public int getProductId() { return productId; }
    /** Getter: returns productName: name, copied from products for display. */
    public String getProductName() { return productName; }
    /** Getter: returns unit: how it is sold, e.g. "kg", "Khay 300g" (tray 300 g). */
    public String getUnit() { return unit; }
    /** Getter: returns price: price of one unit in VND (sale price if the product is on sale). */
    public long getPrice() { return price; }
    /** Getter: returns quantity: how many units the customer wants. */
    public int getQuantity() { return quantity; }
    /** Getter: returns stock: how many units are in stock now (to warn the customer). */
    public int getStock() { return stock; }
    /** Getter: returns voucherEligible: false = clearance product, vouchers do not apply to it. */
    public boolean isVoucherEligible() { return voucherEligible; }
}
