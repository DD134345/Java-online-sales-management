package freshlink.controller;

import freshlink.database.dao.CartDAO;
import freshlink.database.dao.ProductDAO;
import freshlink.database.dao.VoucherDAO;
import freshlink.database.model.CartItem;
import freshlink.database.model.Product;
import freshlink.database.model.Voucher;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * The shopping cart of the logged-in customer, the shipping fee and the voucher preview.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Called by: ShopPanel and ProductDialog ("add to cart"), CartPanel ("Giỏ hàng" = cart tab:
 * change quantity, remove, try a voucher) and CheckoutDialog (totals) of the UI/UX tier.
 * Also used by OrderController (checkout) and RecipeController (add all ingredients).
 * Calls: CartDAO (table cart_items), ProductDAO (stock and active flag of a product) and
 * VoucherDAO (find a voucher by its code) of the Database tier.
 *
 * Java concepts shown:
 * - method overloading: two add(...) methods with different parameters;
 * - static methods for pure calculations (subtotal, shipping fee) that need no object;
 * - public static final constants for the shop rules;
 * - polymorphism: Voucher is abstract, check()/getDiscount() run the code of PercentVoucher or FixedVoucher.
 */
public class CartController {

    /** Orders from 300.000đ are delivered free, otherwise the fee is 15.000đ. */
    public static final long FREE_SHIPPING_FROM = 300000;
    /** The delivery fee in VND for orders below FREE_SHIPPING_FROM. */
    public static final long SHIPPING_FEE = 15000;

    /** Reads and writes the cart_items table. */
    private final CartDAO cartDAO = new CartDAO();
    /** Finds vouchers by code. */
    private final VoucherDAO voucherDAO = new VoucherDAO();
    /** Reads the current stock and price of a product. */
    private final ProductDAO productDAO = new ProductDAO();

    /**
     * The lines of the cart of the logged-in customer.
     *
     * @return one CartItem per product in the cart (with the current price and stock)
     * @throws ShopException the user is not a logged-in customer, or no database
     */
    public ArrayList<CartItem> getItems() throws ShopException {
        // only customers have a cart (admins and shippers do not shop)
        Session.requireRole("CUSTOMER");
        try {
            // SELECT the cart_items rows of this user joined with products
            return cartDAO.getCart(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Adds a product; checks that it is sold and that there is enough stock.
     *
     * @param product  the product shown in the shop
     * @param quantity how many to add
     * @throws ShopException see {@link #add(int, String, int)}
     */
    public void add(Product product, int quantity) throws ShopException {
        // calls the other (overloaded) add method with the id and name of the product
        add(product.getProductId(), product.getName(), quantity);
    }

    /**
     * Overloaded: adds a product by its id (used for the ingredients of a recipe).
     * If the product is already in the cart, the quantities are added together.
     *
     * @param productId id of the product
     * @param name      name of the product (only used in the error messages)
     * @param quantity  how many to add
     * @throws ShopException not a customer, quantity 0 or less, product hidden or deleted,
     *                       not enough stock, or no database
     */
    public void add(int productId, String name, int quantity) throws ShopException {
        Session.requireRole("CUSTOMER");
        // "Số lượng phải lớn hơn 0" = "the quantity must be greater than 0"
        if (quantity <= 0) {
            throw new ShopException("Số lượng phải lớn hơn 0");
        }
        try {
            // read the product again from the database: the GUI may show old data
            Product p = productDAO.findById(productId);
            // an admin can hide a product (active = false): it cannot be bought any more
            // "... hiện không còn bán" = "... is not sold any more"
            if (p == null || !p.isActive()) {
                throw new ShopException(name + " hiện không còn bán");
            }
            // what is already in the cart + what we add must not be more than the stock
            int inCart = cartDAO.getQuantity(Session.userId(), productId);
            // "... chỉ còn 5 kg" = "only 5 kg of ... left"
            if (inCart + quantity > p.getStock()) {
                throw new ShopException(name + " chỉ còn " + p.getStock() + " " + p.getUnit());
            }
            // INSERT a new cart line, or add to the quantity of the existing line (ON CONFLICT ... DO UPDATE)
            cartDAO.addToCart(Session.userId(), productId, quantity);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Changes the quantity of a line; 0 removes the line.
     *
     * @param item     the cart line
     * @param quantity the new quantity (0 or less = remove the line)
     * @throws ShopException not a customer, more than the stock, or no database
     */
    public void setQuantity(CartItem item, int quantity) throws ShopException {
        Session.requireRole("CUSTOMER");
        // cannot ask for more than the shop has ("... chỉ còn ..." = "only ... left")
        if (quantity > item.getStock()) {
            throw new ShopException(item.getProductName() + " chỉ còn " + item.getStock() + " " + item.getUnit());
        }
        try {
            if (quantity <= 0) {
                // DELETE FROM cart_items WHERE user_id = ? AND product_id = ?
                cartDAO.remove(Session.userId(), item.getProductId());
            } else {
                // UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?
                cartDAO.setQuantity(Session.userId(), item.getProductId(), quantity);
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Removes a line from the cart (the same as setting the quantity to 0).
     *
     * @param item the cart line to remove
     * @throws ShopException not a customer, or no database
     */
    public void remove(CartItem item) throws ShopException {
        setQuantity(item, 0);
    }

    // ---- money ----

    /**
     * The sum of all lines (price x quantity) before discount and shipping.
     *
     * @param items the lines of the cart
     * @return the subtotal in VND
     */
    public static long getSubtotal(ArrayList<CartItem> items) {
        long sum = 0;
        // for-each loop over the cart lines
        for (CartItem item : items) {
            // getLineTotal() = current price (sale price if on sale) x quantity
            sum += item.getLineTotal();
        }
        return sum;
    }

    /**
     * Vouchers count only the products that accept vouchers (clearance products do not).
     *
     * @param items the lines of the cart
     * @return the part of the subtotal that a voucher may reduce, in VND
     */
    public static long getVoucherBase(ArrayList<CartItem> items) {
        long sum = 0;
        for (CartItem item : items) {
            // products.voucher_eligible = FALSE for clearance products: skip them
            if (item.isVoucherEligible()) {
                sum += item.getLineTotal();
            }
        }
        return sum;
    }

    /**
     * The shipping fee for an order.
     *
     * @param subtotal the subtotal of the order in VND
     * @return 0 from 300.000đ (free delivery), otherwise 15.000đ
     */
    public static long getShippingFee(long subtotal) {
        return subtotal >= FREE_SHIPPING_FROM ? 0 : SHIPPING_FEE;
    }

    /**
     * Finds and checks a voucher for the cart. Returns the voucher, or throws the reason why it cannot be used.
     * Used by the "Áp dụng" (= "apply") button of the cart and again at checkout.
     *
     * @param code  the code typed by the customer (upper/lower case does not matter)
     * @param items the lines of the cart
     * @return the voucher, ready to calculate the discount
     * @throws ShopException empty code, unknown code, or the voucher cannot be used now
     *                       (switched off, not started, expired, no uses left, order too small)
     */
    public Voucher checkVoucher(String code, ArrayList<CartItem> items) throws ShopException {
        // "Vui lòng nhập mã giảm giá" = "please enter a voucher code"
        if (code == null || code.isBlank()) {
            throw new ShopException("Vui lòng nhập mã giảm giá");
        }
        try {
            // SELECT * FROM vouchers WHERE UPPER(code) = UPPER(?)
            Voucher v = voucherDAO.findByCode(code);
            // "Mã ... không tồn tại" = "code ... does not exist"
            if (v == null) {
                throw new ShopException("Mã " + code.trim().toUpperCase() + " không tồn tại");
            }
            // the voucher rules are in the model class Voucher: active, dates, usage limit,
            // minimum order. They are checked against the voucher-eligible part of the cart only.
            // check() returns null when everything is fine, otherwise the reason (already in Vietnamese)
            String error = v.check(getVoucherBase(items));
            if (error != null) {
                throw new ShopException(error);
            }
            return v;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
