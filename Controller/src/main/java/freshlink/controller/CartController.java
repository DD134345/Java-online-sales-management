package freshlink.controller;

import freshlink.database.dao.CartDAO;
import freshlink.database.dao.ProductDAO;
import freshlink.database.dao.VoucherDAO;
import freshlink.database.model.CartItem;
import freshlink.database.model.Product;
import freshlink.database.model.Voucher;

import java.sql.SQLException;
import java.util.ArrayList;

/** The shopping cart of the logged-in customer, the shipping fee and the voucher preview. */
public class CartController {

    /** Orders from 300.000đ are delivered free, otherwise the fee is 15.000đ. */
    public static final long FREE_SHIPPING_FROM = 300000;
    public static final long SHIPPING_FEE = 15000;

    private final CartDAO cartDAO = new CartDAO();
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final ProductDAO productDAO = new ProductDAO();

    public ArrayList<CartItem> getItems() throws ShopException {
        Session.requireRole("CUSTOMER");
        try {
            return cartDAO.getCart(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Adds a product; checks that it is sold and that there is enough stock. */
    public void add(Product product, int quantity) throws ShopException {
        add(product.getProductId(), product.getName(), quantity);
    }

    /** Overloaded: adds a product by its id (used for the ingredients of a recipe). */
    public void add(int productId, String name, int quantity) throws ShopException {
        Session.requireRole("CUSTOMER");
        if (quantity <= 0) {
            throw new ShopException("Số lượng phải lớn hơn 0");
        }
        try {
            Product p = productDAO.findById(productId);
            if (p == null || !p.isActive()) {
                throw new ShopException(name + " hiện không còn bán");
            }
            int inCart = cartDAO.getQuantity(Session.userId(), productId);
            if (inCart + quantity > p.getStock()) {
                throw new ShopException(name + " chỉ còn " + p.getStock() + " " + p.getUnit());
            }
            cartDAO.addToCart(Session.userId(), productId, quantity);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Changes the quantity of a line; 0 removes the line. */
    public void setQuantity(CartItem item, int quantity) throws ShopException {
        Session.requireRole("CUSTOMER");
        if (quantity > item.getStock()) {
            throw new ShopException(item.getProductName() + " chỉ còn " + item.getStock() + " " + item.getUnit());
        }
        try {
            if (quantity <= 0) {
                cartDAO.remove(Session.userId(), item.getProductId());
            } else {
                cartDAO.setQuantity(Session.userId(), item.getProductId(), quantity);
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void remove(CartItem item) throws ShopException {
        setQuantity(item, 0);
    }

    // ---- money ----

    public static long getSubtotal(ArrayList<CartItem> items) {
        long sum = 0;
        for (CartItem item : items) {
            sum += item.getLineTotal();
        }
        return sum;
    }

    /** Vouchers count only the products that accept vouchers (clearance products do not). */
    public static long getVoucherBase(ArrayList<CartItem> items) {
        long sum = 0;
        for (CartItem item : items) {
            if (item.isVoucherEligible()) {
                sum += item.getLineTotal();
            }
        }
        return sum;
    }

    public static long getShippingFee(long subtotal) {
        return subtotal >= FREE_SHIPPING_FROM ? 0 : SHIPPING_FEE;
    }

    /** Finds and checks a voucher for the cart. Returns the voucher, or throws the reason why it cannot be used. */
    public Voucher checkVoucher(String code, ArrayList<CartItem> items) throws ShopException {
        if (code == null || code.isBlank()) {
            throw new ShopException("Vui lòng nhập mã giảm giá");
        }
        try {
            Voucher v = voucherDAO.findByCode(code);
            if (v == null) {
                throw new ShopException("Mã " + code.trim().toUpperCase() + " không tồn tại");
            }
            long base = getVoucherBase(items);
            String error = v.check(base);
            if (error != null) {
                // The whole cart would be enough: the voucher fails only because clearance products do not count.
                if (base < getSubtotal(items) && v.check(getSubtotal(items)) == null) {
                    if (base == 0) {
                        throw new ShopException("Hàng xả kho không áp dụng mã giảm giá");
                    }
                    throw new ShopException("Hàng xả kho không tính: còn " + Format.money(base)
                            + ", cần từ " + Format.money(v.getMinOrderValue()));
                }
                throw new ShopException(error);
            }
            return v;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
