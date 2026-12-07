package freshlink.controller;

import freshlink.database.dao.OrderDAO;
import freshlink.database.dao.ProductDAO;
import freshlink.database.dao.UserDAO;
import freshlink.database.dao.VoucherDAO;
import freshlink.database.model.Order;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.Product;
import freshlink.database.model.User;
import freshlink.database.model.Voucher;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Back office. Every method first checks that the logged-in user is an admin.
 *
 * Controller tier (tier 2) of the MVC 3-tier design. Called by the admin screens of the UI tier:
 * AdminOrderPanel, AdminProductPanel (+ ProductDialog), AdminVoucherPanel and AdminUserPanel.
 * It calls ProductDAO, OrderDAO, VoucherDAO and UserDAO (Database tier).
 *
 * Why the role check is HERE and not only in the GUI: the GUI hides admin tabs from other users,
 * but the rule must also hold if some other code calls these methods. Session.requireRole("ADMIN")
 * throws a ShopException for anybody who is not an admin.
 *
 * Pattern of every method: 1) role check, 2) validate the input (wrong input -> ShopException with a
 * Vietnamese message for the user), 3) call the DAO, 4) SQLException -> ShopException.database(e).
 */
public class AdminController {

    /** Products with this many or fewer left are shown as "sắp hết hàng" ("almost sold out"). */
    public static final int LOW_STOCK = 10;

    // the DAOs of the Database tier used by the back office
    private final ProductDAO productDAO = new ProductDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final UserDAO userDAO = new UserDAO();

    // ===================== products =====================

    /**
     * All products, also the hidden ones (admin product table).
     *
     * @return every product
     * @throws ShopException if the user is not an admin or the database cannot be reached
     */
    public ArrayList<Product> getAllProducts() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return productDAO.findAll();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Products with LOW_STOCK (10) or fewer left, for the low-stock warning.
     *
     * @return products that should be restocked
     * @throws ShopException if the user is not an admin or the database cannot be reached
     */
    public ArrayList<Product> getLowStockProducts() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return productDAO.getLowStock(LOW_STOCK);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Adds a new product (productId 0) or saves the changes of an existing one.
     *
     * @param p the product filled in the product form
     * @throws ShopException if a field is wrong (see the rules below) or the database fails
     */
    public void saveProduct(Product p) throws ShopException {
        Session.requireRole("ADMIN");
        // rule 1: a name and a selling unit are required
        if (p.getName().isBlank() || p.getUnit().isBlank()) {
            // "please enter the name and the selling unit"
            throw new ShopException("Vui lòng nhập tên và đơn vị bán");
        }
        // rule 2: price above 0, stock not negative (same as the CHECK constraints in schema.sql)
        if (p.getPrice() <= 0 || p.getStock() < 0) {
            // "the price must be greater than 0 and the stock cannot be negative"
            throw new ShopException("Giá phải lớn hơn 0 và tồn kho không được âm");
        }
        // rule 3: a sale price, if there is one, must be positive and lower than the normal price
        if (p.getSalePrice() != null && (p.getSalePrice() <= 0 || p.getSalePrice() >= p.getPrice())) {
            // "the sale price must be lower than the original price"
            throw new ShopException("Giá khuyến mãi phải nhỏ hơn giá gốc");
        }
        try {
            // id 0 = new product -> INSERT; otherwise -> UPDATE the existing row
            if (p.getProductId() == 0) {
                productDAO.insert(p);
            } else {
                productDAO.update(p);
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Adds new goods to the stock of a product ("nhập hàng" = goods received).
     *
     * @param p      the product
     * @param amount how many units arrived (must be &gt; 0)
     * @throws ShopException if the amount is not positive or the database fails
     */
    public void addStock(Product p, int amount) throws ShopException {
        Session.requireRole("ADMIN");
        if (amount <= 0) {
            // "the quantity received must be greater than 0"
            throw new ShopException("Số lượng nhập phải lớn hơn 0");
        }
        try {
            productDAO.changeStock(p.getProductId(), amount);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Hides a product from the shop, or shows it again.
     *
     * @param p the product (its current active state is flipped)
     * @throws ShopException if the user is not an admin or the database fails
     */
    public void toggleProduct(Product p) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            // !p.isActive() = the opposite of the current state
            productDAO.setActive(p.getProductId(), !p.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== orders =====================

    /**
     * All orders, or only the orders with one status (status null = all).
     *
     * @param status the filter chosen in the combo box, or null for all
     * @return the orders
     * @throws ShopException if the user is not an admin or the database fails
     */
    public ArrayList<Order> getOrders(OrderStatus status) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            // ternary operator: no filter -> findAll, otherwise findByStatus
            return status == null ? orderDAO.findAll() : orderDAO.findByStatus(status);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Moves an order to its next step: Chờ xác nhận -> Đã xác nhận -> Đang soạn hàng -> Đang giao -> Đã giao.
     * (pending -> confirmed -> packing -> shipping -> delivered)
     *
     * @param order the order
     * @return the new status
     * @throws ShopException if the order is already finished, no shipper is assigned before shipping,
     *                       or the database fails
     */
    public OrderStatus moveToNextStep(Order order) throws ShopException {
        Session.requireRole("ADMIN");
        // the enum OrderStatus knows its own next step (null when finished)
        OrderStatus next = order.getStatus().next();
        if (next == null) {
            // "the order is already finished (<status>)"
            throw new ShopException("Đơn hàng đã kết thúc (" + order.getStatus().getLabel() + ")");
        }
        // an order cannot go out for delivery without a shipper
        if (next == OrderStatus.SHIPPING && order.getShipperId() == null) {
            // "please choose a delivery driver first"
            throw new ShopException("Hãy chọn nhân viên giao hàng trước");
        }
        try {
            // change the status + add a tracking step with a standard note (transaction in OrderDAO)
            orderDAO.updateStatus(order, next, noteFor(next));
            return next;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The shop cancels an order (e.g. out of stock), with a reason shown in the timeline.
     *
     * @param order  the order
     * @param reason why the shop cancels it
     * @throws ShopException if the order already left the shop or the database fails
     */
    public void cancelOrder(Order order, String reason) throws ShopException {
        Session.requireRole("ADMIN");
        // the enum decides: cancelling is allowed only while PENDING, CONFIRMED or PACKING
        if (!order.getStatus().canChangeTo(OrderStatus.CANCELLED)) {
            // "cannot cancel an order that is <status>"
            throw new ShopException("Không thể hủy đơn " + order.getStatus().getLabel().toLowerCase());
        }
        try {
            // OrderDAO puts the stock back, gives the voucher use back and refunds a paid order
            // "Cửa hàng hủy đơn: ..." = "the shop cancelled the order: ..."
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Cửa hàng hủy đơn: " + reason);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The active shippers, for the "assign shipper" combo box.
     *
     * @return users with role SHIPPER
     * @throws ShopException if the user is not an admin or the database fails
     */
    public ArrayList<User> getShippers() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return userDAO.findByRole("SHIPPER");
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Gives an order to a shipper.
     *
     * @param order   the order
     * @param shipper the chosen shipper
     * @throws ShopException if the order already left the shop or the database fails
     */
    public void assignShipper(Order order, User shipper) throws ShopException {
        Session.requireRole("ADMIN");
        // canCancel() is true exactly while the order is still in the shop (PENDING, CONFIRMED, PACKING)
        if (!order.getStatus().canCancel()) {
            // "a shipper can only be assigned to an order that has not left the shop"
            throw new ShopException("Chỉ giao việc được cho đơn chưa rời cửa hàng");
        }
        try {
            orderDAO.assignShipper(order.getOrderId(), shipper.getUserId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== vouchers =====================

    /**
     * All vouchers for the admin voucher table.
     *
     * @return every voucher
     * @throws ShopException if the user is not an admin or the database fails
     */
    public ArrayList<Voucher> getVouchers() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return voucherDAO.findAll();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Creates a new voucher. type is "PERCENT" or "FIXED". maxDiscount and usageLimit may be null (no limit).
     *
     * @param code        the code customers type (3-30 letters or digits)
     * @param description text shown to the admin and customers
     * @param type        "PERCENT" or "FIXED"
     * @param value       percent (1-100) or amount in VND
     * @param minOrder    smallest order amount
     * @param maxDiscount highest discount in VND, or null
     * @param start       valid from
     * @param end         valid until (must be after start)
     * @param usageLimit  how many times it can be used, or null
     * @throws ShopException if a field is wrong, the code already exists, or the database fails
     */
    public void addVoucher(String code, String description, String type, long value, long minOrder, Long maxDiscount,
                           LocalDateTime start, LocalDateTime end, Integer usageLimit) throws ShopException {
        Session.requireRole("ADMIN");
        // regular expression: only letters and digits, 3 to 30 characters
        if (!code.trim().matches("[A-Za-z0-9]{3,30}")) {
            // "code of 3-30 characters, only letters and digits"
            throw new ShopException("Mã 3-30 ký tự, chỉ gồm chữ và số");
        }
        if (description.isBlank()) {
            // "please enter a description"
            throw new ShopException("Vui lòng nhập mô tả");
        }
        // the value must be positive, and a percentage cannot be more than 100
        if (value <= 0 || (type.equals("PERCENT") && value > 100)) {
            // "invalid discount value (percent: 1-100)"
            throw new ShopException("Giá trị giảm không hợp lệ (phần trăm: 1-100)");
        }
        if (!end.isAfter(start)) {
            // "the end date must be after the start date"
            throw new ShopException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        try {
            // the code must be new (also the database has UNIQUE on the column code)
            if (voucherDAO.findByCode(code) != null) {
                // "code ... already exists"
                throw new ShopException("Mã " + code.toUpperCase() + " đã tồn tại");
            }
            // factory method: creates a PercentVoucher or a FixedVoucher depending on type
            // (id 0 = not saved yet, used count 0, active true)
            Voucher v = Voucher.create(type, 0, code.trim().toUpperCase(), description.trim(), value, minOrder,
                    maxDiscount, start, end, usageLimit, 0, true);
            voucherDAO.insert(v);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Turns a voucher off, or on again.
     *
     * @param v the voucher (its current active state is flipped)
     * @throws ShopException if the user is not an admin or the database fails
     */
    public void toggleVoucher(Voucher v) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            voucherDAO.setActive(v.getVoucherId(), !v.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== users =====================

    /**
     * Users for the admin user table; an empty keyword shows everybody.
     *
     * @param keyword part of the username, name or phone
     * @return matching users
     * @throws ShopException if the user is not an admin or the database fails
     */
    public ArrayList<User> getUsers(String keyword) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return keyword.isBlank() ? userDAO.findAll() : userDAO.search(keyword);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Locks or unlocks an account. An admin cannot lock himself.
     *
     * @param user the account (its active state is flipped)
     * @throws ShopException if the admin tries to lock his own account or the database fails
     */
    public void toggleUser(User user) throws ShopException {
        Session.requireRole("ADMIN");
        // protection: the logged-in admin cannot lock himself out
        if (user.getUserId() == Session.userId()) {
            // "you cannot lock your own account"
            throw new ShopException("Bạn không thể khóa tài khoản của chính mình");
        }
        try {
            userDAO.setActive(user.getUserId(), !user.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The standard text written into the delivery timeline for each step.
     *
     * @param status the new status
     * @return the note ("confirmed by the shop", "packing", "the driver is on the way",
     *         "delivered successfully"), or null for other statuses
     */
    private static String noteFor(OrderStatus status) {
        // switch on an enum: the case labels are the constant names
        switch (status) {
            case CONFIRMED: return "Cửa hàng đã xác nhận";
            case PACKING:   return "Đang soạn hàng";
            case SHIPPING:  return "Nhân viên giao hàng đang trên đường";
            case DELIVERED: return "Giao hàng thành công";
            default:        return null;
        }
    }
}
