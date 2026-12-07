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

/**
 * SQL for the tables orders, order_items and order_tracking.
 *
 * Database tier (tier 3), DAO (Data Access Object). Called by OrderController (checkout, my orders,
 * cancel, receipt), AdminController (all orders, next step, cancel, assign a shipper) and
 * ShipperController (my deliveries, picked up, delivered, failed).
 *
 * The most important idea in this class is the JDBC TRANSACTION:
 *   conn.setAutoCommit(false)  -> the following statements are one unit of work;
 *   conn.commit()              -> all of them are saved together;
 *   conn.rollback()            -> if one fails, all of them are undone.
 * So the database never contains half an order (e.g. an order without items, or stock taken
 * for an order that was not saved).
 *
 * Other concepts: implements DAO&lt;Order&gt;; our own checked exception CheckoutException;
 * multi-catch "catch (SQLException | CheckoutException e)"; enums OrderStatus and PaymentMethod
 * stored as text with name() and read back with valueOf().
 */
public class OrderDAO implements DAO<Order> {

    // ===================== checkout =====================

    /**
     * Saves a new order with its items in ONE transaction:
     * insert the order, insert the items, take the products out of stock,
     * count one use of the voucher, write the first tracking step, empty the cart.
     * If one step fails, nothing is saved (rollback).
     *
     * @param order the new order (totals already calculated by OrderController)
     * @param items the products of the order
     * @return the new order id
     * @throws SQLException      if the database fails (everything is rolled back)
     * @throws CheckoutException a product has not enough stock, or the voucher has no uses left
     */
    public int placeOrder(Order order, ArrayList<OrderItem> items) throws SQLException, CheckoutException {
        // one connection for all steps: a transaction only works inside one connection.
        // (It is not in try-with-resources because we need it in catch for rollback; finally closes it.)
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);   // start of the transaction

            // 1. the order: one row in orders; RETURNING gives back the new order_id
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
                ps.setDate(5, Date.valueOf(order.getDeliveryDate()));   // LocalDate -> SQL DATE
                ps.setString(6, order.getDeliverySlot());
                ps.setObject(7, order.getVoucherId(), Types.INTEGER);   // NULL when no voucher
                ps.setLong(8, order.getSubtotal());
                ps.setLong(9, order.getDiscount());
                ps.setLong(10, order.getShippingFee());
                ps.setLong(11, order.getTotal());
                ps.setString(12, order.getPaymentMethod().name());      // enum -> text, e.g. "COD"
                ps.setString(13, order.getPaymentStatus());
                ps.setString(14, order.getNote());
                ResultSet rs = ps.executeQuery();
                rs.next();
                orderId = rs.getInt(1);
            }

            // 2. the items, and the stock (only if enough is left)
            for (OrderItem item : items) {
                // take the quantity out of stock. "AND stock >= ?" makes the check and the change
                // one atomic step: if two customers buy the last unit at the same time,
                // only one UPDATE can succeed. "AND active" refuses products hidden by the admin.
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE products SET stock = stock - ? WHERE product_id = ? AND active AND stock >= ?")) {
                    ps.setInt(1, item.getQuantity());
                    ps.setInt(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    // 0 rows changed = not enough stock -> stop; the catch below rolls everything back
                    if (ps.executeUpdate() == 0) {
                        // "Sản phẩm ... không còn đủ hàng" = "product ... does not have enough stock left"
                        throw new CheckoutException("Sản phẩm \"" + item.getProductName() + "\" không còn đủ hàng");
                    }
                }
                // save the order line; the name and price are copied so the order never changes later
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
                // count one use; the WHERE refuses it when the usage limit is already reached
                // (usage_limit IS NULL = unlimited)
                try (PreparedStatement ps = conn.prepareStatement("UPDATE vouchers SET used_count = used_count + 1 "
                        + "WHERE voucher_id = ? AND (usage_limit IS NULL OR used_count < usage_limit)")) {
                    ps.setInt(1, order.getVoucherId());
                    if (ps.executeUpdate() == 0) {
                        // "Mã giảm giá đã hết lượt sử dụng" = "the voucher has no uses left"
                        throw new CheckoutException("Mã giảm giá đã hết lượt sử dụng");
                    }
                }
            }

            // 4. first tracking step and empty cart
            // "Đơn hàng đã được đặt" = "the order has been placed"
            addTracking(conn, orderId, OrderStatus.PENDING, "Đơn hàng đã được đặt");
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id = ?")) {
                ps.setInt(1, order.getUserId());
                ps.executeUpdate();
            }

            conn.commit();   // everything worked: save it
            return orderId;
        } catch (SQLException | CheckoutException e) {   // multi-catch (Lecture 6)
            conn.rollback(); // something failed: undo every step
            throw e;         // pass the same exception on to OrderController
        } finally {
            conn.close();    // always give the connection back, success or not
        }
    }

    // ===================== read =====================

    /**
     * From the interface DAO: one order by id.
     *
     * @param id order_id
     * @return the order, or null
     * @throws SQLException if the database cannot be read
     */
    @Override
    public Order findById(int id) throws SQLException {
        ArrayList<Order> list = query("SELECT * FROM orders WHERE order_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * All orders, newest first (admin).
     *
     * @return every order
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<Order> findAll() throws SQLException {
        return query("SELECT * FROM orders ORDER BY created_at DESC, order_id DESC", null);
    }

    /**
     * The order history of one customer, newest first.
     *
     * @param userId the customer
     * @return his or her orders
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Order> findByUser(int userId) throws SQLException {
        return query("SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC, order_id DESC", userId);
    }

    /**
     * All orders with one status, oldest first (admin filter: the oldest waiting order is handled first).
     *
     * @param status the status to show
     * @return the orders with that status
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Order> findByStatus(OrderStatus status) throws SQLException {
        // the enum is stored as its name, e.g. "PENDING"
        return query("SELECT * FROM orders WHERE status = ? ORDER BY created_at, order_id", status.name());
    }

    /**
     * The orders a shipper still has to deliver.
     *
     * @param shipperId the logged-in shipper
     * @return assigned orders that are not finished, sorted by delivery day and time slot
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Order> findByShipper(int shipperId) throws SQLException {
        // only the "open" statuses: delivered and cancelled orders are no longer on the list
        return query("SELECT * FROM orders WHERE shipper_id = ? AND status IN ('CONFIRMED', 'PACKING', 'SHIPPING') "
                + "ORDER BY delivery_date, delivery_slot", shipperId);
    }

    /**
     * The products (lines) of one order.
     *
     * @param orderId the order
     * @return its items in the order they were saved
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<OrderItem> getItems(int orderId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE order_id = ? ORDER BY order_item_id";
        ArrayList<OrderItem> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            // each row -> one OrderItem
            while (rs.next()) {
                list.add(new OrderItem(rs.getInt("order_item_id"), rs.getInt("order_id"), rs.getInt("product_id"),
                        rs.getString("product_name"), rs.getLong("unit_price"), rs.getInt("quantity")));
            }
        }
        return list;
    }

    /**
     * The delivery timeline of an order, oldest step first.
     *
     * @param orderId the order
     * @return one OrderTracking per status change
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<OrderTracking> getTracking(int orderId) throws SQLException {
        String sql = "SELECT * FROM order_tracking WHERE order_id = ? ORDER BY created_at, tracking_id";
        ArrayList<OrderTracking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                // OrderStatus.valueOf turns the text "SHIPPING" back into the enum constant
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
     *
     * @param order     the order (its current values)
     * @param newStatus the new status
     * @param note      text for the tracking step
     * @throws SQLException if the database fails (everything is rolled back)
     */
    public void updateStatus(Order order, OrderStatus newStatus, String note) throws SQLException {
        // start from the current payment status; it may change below
        String paymentStatus = order.getPaymentStatus();
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);   // start of the transaction
            if (newStatus == OrderStatus.CANCELLED) {
                // UPDATE ... FROM (PostgreSQL): join products with the order's items and add each
                // item's quantity back to the stock of its product
                try (PreparedStatement ps = conn.prepareStatement("UPDATE products p SET stock = p.stock + oi.quantity "
                        + "FROM order_items oi WHERE oi.order_id = ? AND oi.product_id = p.product_id")) {
                    ps.setInt(1, order.getOrderId());
                    ps.executeUpdate();
                }
                // give the voucher use back (never below 0)
                if (order.getVoucherId() != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE vouchers SET used_count = used_count - 1 WHERE voucher_id = ? AND used_count > 0")) {
                        ps.setInt(1, order.getVoucherId());
                        ps.executeUpdate();
                    }
                }
                // money already paid online is given back
                if (paymentStatus.equals("PAID")) {
                    paymentStatus = "REFUNDED";
                }
            } else if (newStatus == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
                // cash on delivery: the shipper collected the money when delivering
                paymentStatus = "PAID";
            }
            // save the new status and payment status of the order
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE orders SET status = ?, payment_status = ? WHERE order_id = ?")) {
                ps.setString(1, newStatus.name());
                ps.setString(2, paymentStatus);
                ps.setInt(3, order.getOrderId());
                ps.executeUpdate();
            }
            // add one step to the delivery timeline
            addTracking(conn, order.getOrderId(), newStatus, note);
            conn.commit();     // all steps worked: save
        } catch (SQLException e) {
            conn.rollback();   // one step failed: undo all
            throw e;
        } finally {
            conn.close();
        }
    }

    /**
     * Gives the order to a shipper (admin).
     *
     * @param orderId   the order
     * @param shipperId the shipper's user id
     * @return true if one row was changed
     * @throws SQLException if the database cannot be changed
     */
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

    /**
     * Inserts one row into order_tracking. It receives the connection of the caller, so the row
     * is part of the caller's transaction (it is committed or rolled back together with it).
     *
     * @param conn    the open connection of the running transaction
     * @param orderId the order
     * @param status  the status reached
     * @param note    text shown in the timeline
     * @throws SQLException if the row cannot be inserted
     */
    private void addTracking(Connection conn, int orderId, OrderStatus status, String note) throws SQLException {
        String sql = "INSERT INTO order_tracking (order_id, status, note) VALUES (?, ?, ?)";
        // only the statement is closed here, not the connection (the caller still needs it)
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setString(2, status.name());
            ps.setString(3, note);
            ps.executeUpdate();
        }
    }

    /**
     * Runs a SELECT on orders with zero or one parameter and maps every row.
     *
     * @param sql   the SELECT statement
     * @param param value of the "?", or null when there is no "?"
     * @return the orders found
     * @throws SQLException if the database cannot be read
     */
    private ArrayList<Order> query(String sql, Object param) throws SQLException {
        ArrayList<Order> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // set the parameter only if there is one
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

    /**
     * Mapping: the current row of orders -> an Order object.
     * SQL types are converted to Java types: DATE -> LocalDate, TIMESTAMP -> LocalDateTime,
     * text -> enum with valueOf, nullable INT -> Integer (getObject + cast).
     *
     * @param rs result set positioned on a row of orders
     * @return the order of that row
     * @throws SQLException if a column cannot be read
     */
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
