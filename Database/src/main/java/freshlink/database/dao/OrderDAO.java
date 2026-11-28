package freshlink.database.dao;

import freshlink.database.CheckoutException;
import freshlink.database.DBConnection;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.OrderTracking;
import freshlink.database.model.PaymentMethod;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;

/** SQL for the tables orders, order_items and order_tracking. */
public class OrderDAO implements DAO<Order> {

    // ===================== checkout =====================

    /**
     * Saves a new order with its items in ONE transaction:
     * insert the order, insert the items, take the products out of stock,
     * count one use of the voucher, write the first tracking step, empty the cart.
     * If one step fails, nothing is saved (rollback).
     *
     * @return the new order id
     * @throws CheckoutException a product has not enough stock, or the voucher has no uses left
     */
    public int placeOrder(Order order, ArrayList<OrderItem> items) throws SQLException, CheckoutException {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);   // start of the transaction

            // 1. the order
            String orderSql = "INSERT INTO orders (user_id, receiver_name, receiver_phone, delivery_address, "
                    + "delivery_date, delivery_slot, voucher_id, subtotal, discount, shipping_fee, total, "
                    + "payment_method, payment_status, note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "RETURNING order_id";
            int orderId;
            try (PreparedStatement ps = conn.prepareStatement(orderSql)) {
                ps.setInt(1, order.getUserId());
                ps.setString(2, order.getReceiverName());
                ps.setString(3, order.getReceiverPhone());
                ps.setString(4, order.getDeliveryAddress());
                ps.setDate(5, Date.valueOf(order.getDeliveryDate()));
                ps.setString(6, order.getDeliverySlot());
                ps.setObject(7, order.getVoucherId(), Types.INTEGER);
                ps.setLong(8, order.getSubtotal());
                ps.setLong(9, order.getDiscount());
                ps.setLong(10, order.getShippingFee());
                ps.setLong(11, order.getTotal());
                ps.setString(12, order.getPaymentMethod().name());
                ps.setString(13, order.getPaymentStatus());
                ps.setString(14, order.getNote());
                ResultSet rs = ps.executeQuery();
                rs.next();
                orderId = rs.getInt(1);
            }

            // 2. the items, and the stock (only if enough is left)
            for (OrderItem item : items) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE products SET stock = stock - ? WHERE product_id = ? AND active AND stock >= ?")) {
                    ps.setInt(1, item.getQuantity());
                    ps.setInt(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    if (ps.executeUpdate() == 0) {
                        throw new CheckoutException("Sản phẩm \"" + item.getProductName() + "\" không còn đủ hàng");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("INSERT INTO order_items "
                        + "(order_id, product_id, product_name, unit_price, quantity) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, item.getProductId());
                    ps.setString(3, item.getProductName());
                    ps.setLong(4, item.getUnitPrice());
                    ps.setInt(5, item.getQuantity());
                    ps.executeUpdate();
                }
            }

            // 3. the voucher (only if it still has uses left)
            if (order.getVoucherId() != null) {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE vouchers SET used_count = used_count + 1 "
                        + "WHERE voucher_id = ? AND (usage_limit IS NULL OR used_count < usage_limit)")) {
                    ps.setInt(1, order.getVoucherId());
                    if (ps.executeUpdate() == 0) {
                        throw new CheckoutException("Mã giảm giá đã hết lượt sử dụng");
                    }
                }
            }

            // 4. first tracking step and empty cart
            addTracking(conn, orderId, OrderStatus.PENDING, "Đơn hàng đã được đặt");
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id = ?")) {
                ps.setInt(1, order.getUserId());
                ps.executeUpdate();
            }

            conn.commit();   // everything worked: save it
            return orderId;
        } catch (SQLException | CheckoutException e) {   // multi-catch (Lecture 6)
            conn.rollback(); // something failed: undo every step
            throw e;
        } finally {
            conn.close();
        }
    }

    // ===================== read =====================

    @Override
    public Order findById(int id) throws SQLException {
        ArrayList<Order> list = query("SELECT * FROM orders WHERE order_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /** All orders, newest first (admin). */
    @Override
    public ArrayList<Order> findAll() throws SQLException {
        return query("SELECT * FROM orders ORDER BY created_at DESC, order_id DESC", null);
    }

    /** The order history of one customer, newest first. */
    public ArrayList<Order> findByUser(int userId) throws SQLException {
        return query("SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC, order_id DESC", userId);
    }

    /** All orders with one status, oldest first (admin filter). */
    public ArrayList<Order> findByStatus(OrderStatus status) throws SQLException {
        return query("SELECT * FROM orders WHERE status = ? ORDER BY created_at, order_id", status.name());
    }

    /** The orders a shipper still has to deliver. */
    public ArrayList<Order> findByShipper(int shipperId) throws SQLException {
        return query("SELECT * FROM orders WHERE shipper_id = ? AND status IN ('CONFIRMED', 'PACKING', 'SHIPPING') "
                + "ORDER BY delivery_date, delivery_slot", shipperId);
    }

    public ArrayList<OrderItem> getItems(int orderId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE order_id = ? ORDER BY order_item_id";
        ArrayList<OrderItem> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new OrderItem(rs.getInt("order_item_id"), rs.getInt("order_id"), rs.getInt("product_id"),
                        rs.getString("product_name"), rs.getLong("unit_price"), rs.getInt("quantity")));
            }
        }
        return list;
    }

    /** The delivery timeline of an order, oldest step first. */
    public ArrayList<OrderTracking> getTracking(int orderId) throws SQLException {
        String sql = "SELECT * FROM order_tracking WHERE order_id = ? ORDER BY created_at, tracking_id";
        ArrayList<OrderTracking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new OrderTracking(OrderStatus.valueOf(rs.getString("status")), rs.getString("note"),
                        rs.getTimestamp("created_at").toLocalDateTime()));
            }
        }
        return list;
    }

    // ===================== change =====================

    /**
     * Changes the status of an order and adds a tracking step, in one transaction.
     * CANCELLED: the products go back into stock, the voucher use is given back, a paid order is refunded.
     * DELIVERED: a cash (COD) order becomes paid.
     * (The Controller checks first that the change is allowed.)
     */
    public void updateStatus(Order order, OrderStatus newStatus, String note) throws SQLException {
        String paymentStatus = order.getPaymentStatus();
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);
            if (newStatus == OrderStatus.CANCELLED) {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE products p SET stock = p.stock + oi.quantity "
                        + "FROM order_items oi WHERE oi.order_id = ? AND oi.product_id = p.product_id")) {
                    ps.setInt(1, order.getOrderId());
                    ps.executeUpdate();
                }
                if (order.getVoucherId() != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE vouchers SET used_count = used_count - 1 WHERE voucher_id = ? AND used_count > 0")) {
                        ps.setInt(1, order.getVoucherId());
                        ps.executeUpdate();
                    }
                }
                if (paymentStatus.equals("PAID")) {
                    paymentStatus = "REFUNDED";
                }
            } else if (newStatus == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
                paymentStatus = "PAID";
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE orders SET status = ?, payment_status = ? WHERE order_id = ?")) {
                ps.setString(1, newStatus.name());
                ps.setString(2, paymentStatus);
                ps.setInt(3, order.getOrderId());
                ps.executeUpdate();
            }
            addTracking(conn, order.getOrderId(), newStatus, note);
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.close();
        }
    }

    /** Gives the order to a shipper (admin). */
    public boolean assignShipper(int orderId, int shipperId) throws SQLException {
        String sql = "UPDATE orders SET shipper_id = ? WHERE order_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, shipperId);
            ps.setInt(2, orderId);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== helpers =====================

    private void addTracking(Connection conn, int orderId, OrderStatus status, String note) throws SQLException {
        String sql = "INSERT INTO order_tracking (order_id, status, note) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setString(2, status.name());
            ps.setString(3, note);
            ps.executeUpdate();
        }
    }

    private ArrayList<Order> query(String sql, Object param) throws SQLException {
        ArrayList<Order> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setObject(1, param);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toOrder(rs));
            }
        }
        return list;
    }

    private static Order toOrder(ResultSet rs) throws SQLException {
        return new Order(rs.getInt("order_id"), rs.getInt("user_id"), rs.getString("receiver_name"),
                rs.getString("receiver_phone"), rs.getString("delivery_address"),
                rs.getDate("delivery_date").toLocalDate(), rs.getString("delivery_slot"),
                (Integer) rs.getObject("voucher_id"), rs.getLong("subtotal"), rs.getLong("discount"),
                rs.getLong("shipping_fee"), rs.getLong("total"),
                PaymentMethod.valueOf(rs.getString("payment_method")), rs.getString("payment_status"),
                OrderStatus.valueOf(rs.getString("status")), rs.getString("note"),
                (Integer) rs.getObject("shipper_id"), rs.getTimestamp("created_at").toLocalDateTime());
    }
}
