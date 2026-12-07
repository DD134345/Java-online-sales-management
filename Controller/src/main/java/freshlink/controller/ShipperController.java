package freshlink.controller;

import freshlink.database.dao.OrderDAO;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * The work of a delivery driver: see the assigned orders and update them.
 *
 * Controller tier (tier 2) of the MVC 3-tier design. Called by ShipperPanel (UI tier); it calls
 * OrderDAO (Database tier). It holds the business rules of delivery:
 * - only a logged-in SHIPPER may use it, and only for orders the admin gave to him or her;
 * - the steps must happen in order: picked up (SHIPPING) -> delivered (DELIVERED) or failed (CANCELLED).
 * OrderDAO.updateStatus then does the database work in one transaction
 * (stock back on failure, COD order paid on delivery, tracking step).
 */
public class ShipperController {

    private final OrderDAO orderDAO = new OrderDAO();   // SQL for orders

    /**
     * The orders the logged-in shipper still has to deliver.
     *
     * @return assigned, unfinished orders
     * @throws ShopException if the user is not a shipper, or the database cannot be reached
     */
    public ArrayList<Order> getMyDeliveries() throws ShopException {
        // role check first: customers and admins cannot open the shipper list
        Session.requireRole("SHIPPER");
        try {
            return orderDAO.findByShipper(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The products of an order (so the shipper can check the goods).
     *
     * @param order the order
     * @return its items
     * @throws ShopException if the database cannot be reached
     */
    public ArrayList<OrderItem> getItems(Order order) throws ShopException {
        try {
            return orderDAO.getItems(order.getOrderId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * "Đã lấy hàng": the shipper takes the goods, the order is now "Đang giao".
     * ("Đã lấy hàng" = "picked up", "Đang giao" = "being delivered".)
     *
     * @param order the order
     * @throws ShopException if it is not this shipper's order or it is not waiting to be picked up
     */
    public void pickUp(Order order) throws ShopException {
        // must be a shipper, and this order must be assigned to him / her
        checkMine(order);
        // the goods can be taken only when the shop has confirmed or is packing the order
        if (order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.PACKING) {
            // "Đơn này không chờ lấy hàng" = "this order is not waiting to be picked up"
            throw new ShopException("Đơn này không chờ lấy hàng");
        }
        // "the shipper has picked up the goods and is on the way"
        change(order, OrderStatus.SHIPPING, "Nhân viên giao hàng đã lấy hàng, đang trên đường");
    }

    /**
     * "Đã giao": the customer received the goods (a COD order becomes paid).
     *
     * @param order the order
     * @throws ShopException if it is not this shipper's order or it was not picked up yet
     */
    public void delivered(Order order) throws ShopException {
        checkMine(order);
        // only an order that is on the way can be delivered
        if (order.getStatus() != OrderStatus.SHIPPING) {
            // "press 'Đã lấy hàng' (picked up) first"
            throw new ShopException("Hãy bấm \"Đã lấy hàng\" trước");
        }
        // "Giao hàng thành công" = "delivered successfully"; OrderDAO marks a COD order as PAID
        change(order, OrderStatus.DELIVERED, "Giao hàng thành công");
    }

    /**
     * The goods could not be delivered: the order is cancelled with the reason and the stock goes back.
     *
     * @param order  the order
     * @param reason why it failed (required), e.g. "customer not at home"
     * @throws ShopException if it is not this shipper's order, not on the way, or the reason is empty
     */
    public void failed(Order order, String reason) throws ShopException {
        checkMine(order);
        // only an order that is on the way can fail
        if (order.getStatus() != OrderStatus.SHIPPING) {
            // "only report failed delivery for an order that is being delivered"
            throw new ShopException("Chỉ báo giao thất bại cho đơn đang giao");
        }
        // a reason must be typed, it is shown to the customer in the timeline
        if (reason == null || reason.isBlank()) {
            // "please enter the reason"
            throw new ShopException("Vui lòng nhập lý do");
        }
        try {
            // CANCELLED: OrderDAO puts the products back into stock and refunds a paid order
            // "Giao thất bại: ..." = "delivery failed: ..."
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Giao thất bại: " + reason.trim());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Security check used by every action: the user is a shipper AND the order is assigned to him / her.
     *
     * @param order the order to check
     * @throws ShopException if one of the two conditions is false
     */
    private void checkMine(Order order) throws ShopException {
        Session.requireRole("SHIPPER");
        // getShipperId() is an Integer: null = no shipper yet; otherwise it must be the logged-in user
        if (order.getShipperId() == null || order.getShipperId() != Session.userId()) {
            // "this order was not given to you"
            throw new ShopException("Đơn này không được giao cho bạn");
        }
    }

    /**
     * Helper: changes the status through OrderDAO and turns a database error into a ShopException.
     *
     * @param order  the order
     * @param status the new status
     * @param note   text for the delivery timeline
     * @throws ShopException if the database cannot be reached
     */
    private void change(Order order, OrderStatus status, String note) throws ShopException {
        try {
            orderDAO.updateStatus(order, status, note);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
