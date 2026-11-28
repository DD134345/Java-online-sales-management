package freshlink.controller;

import freshlink.database.CheckoutException;
import freshlink.database.dao.OrderDAO;
import freshlink.database.model.Address;
import freshlink.database.model.CartItem;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.OrderTracking;
import freshlink.database.model.PaymentMethod;
import freshlink.database.model.Voucher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/** Checkout, order history, tracking, cancelling and receipts for the logged-in customer. */
public class OrderController {

    /** The delivery time slots of a day. */
    public static final String[] DELIVERY_SLOTS = {
            "08:00-10:00", "10:00-12:00", "14:00-16:00", "16:00-18:00", "18:00-20:00"};

    /** How many days ahead a customer may choose. */
    public static final int MAX_DAYS_AHEAD = 7;

    private final OrderDAO orderDAO = new OrderDAO();
    private final CartController cartController = new CartController();

    /** Today and the next days that can be chosen for delivery. */
    public static ArrayList<LocalDate> getDeliveryDates() {
        ArrayList<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i <= MAX_DAYS_AHEAD; i++) {
            dates.add(LocalDate.now().plusDays(i));
        }
        return dates;
    }

    /**
     * Turns the cart into an order. The prices are read again from the database,
     * the voucher is checked again and the totals are calculated here, never taken from the GUI.
     */
    public Order checkout(Address address, LocalDate date, String slot, PaymentMethod payment,
                          String voucherCode, String note) throws ShopException {
        Session.requireRole("CUSTOMER");
        if (address == null) {
            throw new ShopException("Vui lòng chọn địa chỉ giao hàng");
        }
        if (date == null || date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusDays(MAX_DAYS_AHEAD))) {
            throw new ShopException("Ngày giao phải từ hôm nay đến " + MAX_DAYS_AHEAD + " ngày tới");
        }
        if (slot == null || payment == null) {
            throw new ShopException("Vui lòng chọn khung giờ và cách thanh toán");
        }
        ArrayList<CartItem> cart = cartController.getItems();
        if (cart.isEmpty()) {
            throw new ShopException("Giỏ hàng đang trống");
        }

        long subtotal = CartController.getSubtotal(cart);
        long discount = 0;
        Order order = new Order(Session.userId(), address.getReceiverName(), address.getPhone(),
                address.getFullAddress(), date, slot, payment, note == null || note.isBlank() ? null : note.trim());
        if (voucherCode != null && !voucherCode.isBlank()) {
            Voucher v = cartController.checkVoucher(voucherCode, cart);
            discount = v.getDiscount(CartController.getVoucherBase(cart));
            order.setVoucherId(v.getVoucherId());
        }
        order.setAmounts(subtotal, discount, CartController.getShippingFee(subtotal));
        if (payment.isOnline()) {
            order.setPaymentStatus("PAID");   // online payment is only simulated in this project
        }

        ArrayList<OrderItem> items = new ArrayList<>();
        for (CartItem c : cart) {
            items.add(new OrderItem(c));
        }
        try {
            int id = orderDAO.placeOrder(order, items);
            return orderDAO.findById(id);
        } catch (CheckoutException e) {
            throw new ShopException(e.getMessage());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<Order> getMyOrders() throws ShopException {
        try {
            return orderDAO.findByUser(Session.userId());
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

    public ArrayList<OrderTracking> getTracking(Order order) throws ShopException {
        try {
            return orderDAO.getTracking(order.getOrderId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** A customer may cancel his or her own order while it is "Chờ xác nhận" or "Đã xác nhận". */
    public void cancel(Order order) throws ShopException {
        Session.requireRole("CUSTOMER");
        if (order.getUserId() != Session.userId()) {
            throw new ShopException("Đây không phải đơn hàng của bạn");
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ShopException("Đơn hàng " + order.getStatus().getLabel().toLowerCase() + ", không thể hủy");
        }
        try {
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Khách hàng hủy đơn");
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** Writes a receipt of the order into a text file (Lecture 6: writing files). */
    public void exportReceipt(Order order, File file) throws ShopException {
        ArrayList<OrderItem> items = getItems(order);
        try (PrintWriter out = new PrintWriter(new FileOutputStream(file), true, StandardCharsets.UTF_8)) {
            out.println("FRESHLINK - HÓA ĐƠN " + order.getOrderCode());
            out.println("Ngày đặt:   " + Format.dateTime(order.getCreatedAt()));
            out.println("Người nhận: " + order.getReceiverName() + " - " + order.getReceiverPhone());
            out.println("Địa chỉ:    " + order.getDeliveryAddress());
            out.println("Giao lúc:   " + Format.date(order.getDeliveryDate()) + " " + order.getDeliverySlot());
            out.println("----------------------------------------------------------");
            for (OrderItem i : items) {
                out.printf("%-32s %3d x %10s = %12s%n", i.getProductName(), i.getQuantity(),
                        Format.money(i.getUnitPrice()), Format.money(i.getLineTotal()));
            }
            out.println("----------------------------------------------------------");
            out.printf("%-45s %12s%n", "Tạm tính", Format.money(order.getSubtotal()));
            out.printf("%-45s %12s%n", "Giảm giá", "-" + Format.money(order.getDiscount()));
            out.printf("%-45s %12s%n", "Phí giao hàng", Format.money(order.getShippingFee()));
            out.printf("%-45s %12s%n", "TỔNG CỘNG", Format.money(order.getTotal()));
            out.println("Thanh toán: " + order.getPaymentMethod().getLabel() + " (" + order.getPaymentStatus() + ")");
            out.println("Trạng thái: " + order.getStatus().getLabel());
        } catch (IOException e) {
            throw new ShopException("Không ghi được tệp: " + e.getMessage(), e);
        }
    }
}
