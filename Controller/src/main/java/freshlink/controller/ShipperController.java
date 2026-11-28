package freshlink.controller;

import freshlink.database.dao.OrderDAO;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;

import java.sql.SQLException;
import java.util.ArrayList;

/** The work of a delivery driver: see the assigned orders and update them. */
public class ShipperController {

    private final OrderDAO orderDAO = new OrderDAO();

    public ArrayList<Order> getMyDeliveries() throws ShopException {
        Session.requireRole("SHIPPER");
        try {
            return orderDAO.findByShipper(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<OrderItem> getItems(Order order) throws ShopException {
        try {
            return orderDAO.getItems(order.getOrderId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** "Đã lấy hàng": the shipper takes the goods, the order is now "Đang giao". */
    public void pickUp(Order order) throws ShopException {
        checkMine(order);
        if (order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.PACKING) {
            throw new ShopException("Đơn này không chờ lấy hàng");
        }
        change(order, OrderStatus.SHIPPING, "Nhân viên giao hàng đã lấy hàng, đang trên đường");
    }

    /** "Đã giao": the customer received the goods (a COD order becomes paid). */
    public void delivered(Order order) throws ShopException {
        checkMine(order);
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new ShopException("Hãy bấm \"Đã lấy hàng\" trước");
        }
        change(order, OrderStatus.DELIVERED, "Giao hàng thành công");
    }

    /** The goods could not be delivered: the order is cancelled with the reason and the stock goes back. */
    public void failed(Order order, String reason) throws ShopException {
        checkMine(order);
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new ShopException("Chỉ báo giao thất bại cho đơn đang giao");
        }
        if (reason == null || reason.isBlank()) {
            throw new ShopException("Vui lòng nhập lý do");
        }
        try {
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Giao thất bại: " + reason.trim());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    private void checkMine(Order order) throws ShopException {
        Session.requireRole("SHIPPER");
        if (order.getShipperId() == null || order.getShipperId() != Session.userId()) {
            throw new ShopException("Đơn này không được giao cho bạn");
        }
    }

    private void change(Order order, OrderStatus status, String note) throws ShopException {
        try {
            orderDAO.updateStatus(order, status, note);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
