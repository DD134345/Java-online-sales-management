package freshlink.database.model;

/** A product of the shop. Prices are in VND. salePrice is null when the product is not on sale. */
public class Product {

    private int productId;
    private int categoryId;
    private String name;
    private String unit;
    private long price;
    private Long salePrice;
    private int stock;
    private String origin;
    private String description;
    private boolean voucherEligible;
    private boolean active;

    public Product(int productId, int categoryId, String name, String unit, long price, Long salePrice,
                   int stock, String origin, String description, boolean voucherEligible, boolean active) {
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

    /** The price the customer pays now. */
    public long getFinalPrice() {
        if (salePrice != null) {
            return salePrice;
        }
        return price;
    }

    public boolean isOnSale() {
        return salePrice != null;
    }

    /** Discount in percent, e.g. 12 means "-12%". */
    public int getDiscountPercent() {
        if (salePrice == null) {
            return 0;
        }
        return (int) Math.round((price - salePrice) * 100.0 / price);
    }

    public boolean isInStock() {
        return stock > 0;
    }

    public int getProductId() { return productId; }
    public int getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getUnit() { return unit; }
    public long getPrice() { return price; }
    public Long getSalePrice() { return salePrice; }
    public int getStock() { return stock; }
    public String getOrigin() { return origin; }
    public String getDescription() { return description; }
    public boolean isVoucherEligible() { return voucherEligible; }
    public boolean isActive() { return active; }

    public void setProductId(int productId) { this.productId = productId; }

    @Override
    public String toString() {
        return name + " (" + unit + ")";
    }
}
