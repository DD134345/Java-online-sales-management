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

/** Back office. Every method first checks that the logged-in user is an admin. */
public class AdminController {

    /** Products with this many or fewer left are shown as "sắp hết hàng". */
    public static final int LOW_STOCK = 10;

    private final ProductDAO productDAO = new ProductDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final UserDAO userDAO = new UserDAO();

    // ===================== products =====================

    public ArrayList<Product> getAllProducts() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return productDAO.findAll();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<Product> getLowStockProducts() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return productDAO.getLowStock(LOW_STOCK);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Adds a new product (productId 0) or saves the changes of an existing one. */
    public void saveProduct(Product p) throws ShopException {
        Session.requireRole("ADMIN");
        if (p.getName().isBlank() || p.getUnit().isBlank()) {
            throw new ShopException("Vui lòng nhập tên và đơn vị bán");
        }
        if (p.getPrice() <= 0 || p.getStock() < 0) {
            throw new ShopException("Giá phải lớn hơn 0 và tồn kho không được âm");
        }
        if (p.getSalePrice() != null && (p.getSalePrice() <= 0 || p.getSalePrice() >= p.getPrice())) {
            throw new ShopException("Giá khuyến mãi phải nhỏ hơn giá gốc");
        }
        try {
            if (p.getProductId() == 0) {
                productDAO.insert(p);
            } else {
                productDAO.update(p);
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void addStock(Product p, int amount) throws ShopException {
        Session.requireRole("ADMIN");
        if (amount <= 0) {
            throw new ShopException("Số lượng nhập phải lớn hơn 0");
        }
        try {
            productDAO.changeStock(p.getProductId(), amount);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Hides a product from the shop, or shows it again. */
    public void toggleProduct(Product p) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            productDAO.setActive(p.getProductId(), !p.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== orders =====================

    /** All orders, or only the orders with one status (status null = all). */
    public ArrayList<Order> getOrders(OrderStatus status) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return status == null ? orderDAO.findAll() : orderDAO.findByStatus(status);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Moves an order to its next step: Chờ xác nhận -> Đã xác nhận -> Đang soạn hàng -> Đang giao -> Đã giao. */
    public OrderStatus moveToNextStep(Order order) throws ShopException {
        Session.requireRole("ADMIN");
        OrderStatus next = order.getStatus().next();
        if (next == null) {
            throw new ShopException("Đơn hàng đã kết thúc (" + order.getStatus().getLabel() + ")");
        }
        if (next == OrderStatus.SHIPPING && order.getShipperId() == null) {
            throw new ShopException("Hãy chọn nhân viên giao hàng trước");
        }
        try {
            orderDAO.updateStatus(order, next, noteFor(next));
            return next;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void cancelOrder(Order order, String reason) throws ShopException {
        Session.requireRole("ADMIN");
        if (!order.getStatus().canChangeTo(OrderStatus.CANCELLED)) {
            throw new ShopException("Không thể hủy đơn " + order.getStatus().getLabel().toLowerCase());
        }
        try {
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Cửa hàng hủy đơn: " + reason);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<User> getShippers() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return userDAO.findByRole("SHIPPER");
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void assignShipper(Order order, User shipper) throws ShopException {
        Session.requireRole("ADMIN");
        if (!order.getStatus().canCancel()) {
            throw new ShopException("Chỉ giao việc được cho đơn chưa rời cửa hàng");
        }
        try {
            orderDAO.assignShipper(order.getOrderId(), shipper.getUserId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== vouchers =====================

    public ArrayList<Voucher> getVouchers() throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return voucherDAO.findAll();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** type is "PERCENT" or "FIXED". maxDiscount and usageLimit may be null (no limit). */
    public void addVoucher(String code, String description, String type, long value, long minOrder, Long maxDiscount,
                           LocalDateTime start, LocalDateTime end, Integer usageLimit) throws ShopException {
        Session.requireRole("ADMIN");
        if (!code.trim().matches("[A-Za-z0-9]{3,30}")) {
            throw new ShopException("Mã 3-30 ký tự, chỉ gồm chữ và số");
        }
        if (description.isBlank()) {
            throw new ShopException("Vui lòng nhập mô tả");
        }
        if (value <= 0 || (type.equals("PERCENT") && value > 100)) {
            throw new ShopException("Giá trị giảm không hợp lệ (phần trăm: 1-100)");
        }
        if (!end.isAfter(start)) {
            throw new ShopException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        try {
            if (voucherDAO.findByCode(code) != null) {
                throw new ShopException("Mã " + code.toUpperCase() + " đã tồn tại");
            }
            Voucher v = Voucher.create(type, 0, code.trim().toUpperCase(), description.trim(), value, minOrder,
                    maxDiscount, start, end, usageLimit, 0, true);
            voucherDAO.insert(v);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void toggleVoucher(Voucher v) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            voucherDAO.setActive(v.getVoucherId(), !v.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ===================== users =====================

    public ArrayList<User> getUsers(String keyword) throws ShopException {
        Session.requireRole("ADMIN");
        try {
            return keyword.isBlank() ? userDAO.findAll() : userDAO.search(keyword);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Locks or unlocks an account. An admin cannot lock himself. */
    public void toggleUser(User user) throws ShopException {
        Session.requireRole("ADMIN");
        if (user.getUserId() == Session.userId()) {
            throw new ShopException("Bạn không thể khóa tài khoản của chính mình");
        }
        try {
            userDAO.setActive(user.getUserId(), !user.isActive());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    private static String noteFor(OrderStatus status) {
        switch (status) {
            case CONFIRMED: return "Cửa hàng đã xác nhận";
            case PACKING:   return "Đang soạn hàng";
            case SHIPPING:  return "Nhân viên giao hàng đang trên đường";
            case DELIVERED: return "Giao hàng thành công";
            default:        return null;
        }
    }
}
