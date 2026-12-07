package freshlink.database.model;

/**
 * A product of the shop. Prices are in VND. salePrice is null when the product is not on sale.
 *
 * Database tier (tier 3), model class. One Product object = one row of the table products.
 * ProductDAO creates these objects from the database (method toProduct) and saves them
 * (insert / update). The Controller tier uses them for the shop, the cart check and the admin
 * product screen; the UI tier only shows them.
 *
 * OOP concepts shown:
 * - encapsulation: all fields are private and are read through getters;
 * - "derived" values are calculated by methods (getFinalPrice, getDiscountPercent) instead of
 *   being stored twice, so they can never be out of date;
 * - wrapper class Long for salePrice, because a primitive long cannot be null ("no sale price");
 * - overriding toString() from the class Object.
 */
public class Product {

    private int productId;            // primary key products.product_id (0 until the product is saved)
    private int categoryId;           // the (sub-)category it belongs to, foreign key to categories
    private String name;              // product name, e.g. "Thịt ba rọi heo"
    private String unit;              // how it is sold, e.g. "Khay 300g" (tray 300 g) or "kg"
    private long price;               // normal price in VND
    private Long salePrice;           // price during a sale, or null when not on sale
    private int stock;                // how many units are left in the shop
    private String origin;            // where it comes from, e.g. "Đà Lạt" (may be null)
    private String description;       // longer text shown in the product details (may be null)
    private boolean voucherEligible;  // false for clearance products: vouchers do not apply to them
    private boolean active;           // false = hidden by the admin, customers cannot buy it

    /**
     * Creates a product object with all its values (used by ProductDAO and the admin product form).
     *
     * @param productId       primary key (0 for a new product)
     * @param categoryId      id of its category
     * @param name            product name
     * @param unit            selling unit, e.g. "kg"
     * @param price           normal price in VND
     * @param salePrice       sale price in VND, or null if not on sale
     * @param stock           units in stock
     * @param origin          origin (may be null)
     * @param description     description (may be null)
     * @param voucherEligible true if vouchers can be used on it
     * @param active          true if customers can see and buy it
     */
    public Product(int productId, int categoryId, String name, String unit, long price, Long salePrice,
                   int stock, String origin, String description, boolean voucherEligible, boolean active) {
        // copy every parameter into its private field
        this.productId = productId;
        this.categoryId = categoryId;
        this.name = name;
        this.unit = unit;
        this.price = price;
        this.salePrice = salePrice;
        this.stock = stock;
        this.origin = origin;
        this.description = description;
        this.voucherEligible = voucherEligible;
        this.active = active;
    }

    /**
     * The price the customer pays now.
     *
     * @return the sale price when there is one, otherwise the normal price
     */
    public long getFinalPrice() {
        // on sale: the lower sale price is used (auto-unboxing turns the Long into a long)
        if (salePrice != null) {
            return salePrice;
        }
        // not on sale: the normal price
        return price;
    }

    /** @return true if the product has a sale price at the moment */
    public boolean isOnSale() {
        return salePrice != null;
    }

    /**
     * Discount in percent, e.g. 12 means "-12%".
     *
     * @return the rounded percentage saved by the sale price, 0 if not on sale
     */
    public int getDiscountPercent() {
        // no sale price: no discount
        if (salePrice == null) {
            return 0;
        }
        // (old - new) / old * 100; 100.0 makes it a double division, then it is rounded to a whole number
        return (int) Math.round((price - salePrice) * 100.0 / price);
    }

    /** @return true if at least one unit is left */
    public boolean isInStock() {
        return stock > 0;
    }

    // ---- Getters (encapsulation: the private fields are read only through these methods) ----
    /** Getter: returns productId: primary key products.product_id (0 until the product is saved). */
    public int getProductId() { return productId; }
    /** Getter: returns categoryId: the (sub-)category it belongs to, foreign key to categories. */
    public int getCategoryId() { return categoryId; }
    /** Getter: returns name: product name, e.g. "Thịt ba rọi heo". */
    public String getName() { return name; }
    /** Getter: returns unit: how it is sold, e.g. "Khay 300g" (tray 300 g) or "kg". */
    public String getUnit() { return unit; }
    /** Getter: returns price: normal price in VND. */
    public long getPrice() { return price; }
    /** Getter: returns salePrice: price during a sale, or null when not on sale. */
    public Long getSalePrice() { return salePrice; }
    /** Getter: returns stock: how many units are left in the shop. */
    public int getStock() { return stock; }
    /** Getter: returns origin: where it comes from, e.g. "Đà Lạt" (may be null). */
    public String getOrigin() { return origin; }
    /** Getter: returns description: longer text shown in the product details (may be null). */
    public String getDescription() { return description; }
    /** Getter: returns voucherEligible: false for clearance products: vouchers do not apply to them. */
    public boolean isVoucherEligible() { return voucherEligible; }
    /** Getter: returns active: false = hidden by the admin, customers cannot buy it. */
    public boolean isActive() { return active; }

    // ---- Setter: only the id can change, ProductDAO sets it after INSERT ... RETURNING product_id ----
    /** Setter: changes productId: primary key products.product_id (0 until the product is saved). */
    public void setProductId(int productId) { this.productId = productId; }

    /** Text used when a product is shown in a list or combo box, e.g. "Cà rốt (kg)". */
    @Override
    public String toString() {
        return name + " (" + unit + ")";
    }
}
