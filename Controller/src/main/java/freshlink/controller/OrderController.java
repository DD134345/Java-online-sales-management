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

/**
 * Checkout, order history, tracking, cancelling and receipts for the logged-in customer.
 *
 * Controller tier (tier 2) of the MVC 3-tier design. Called by CheckoutDialog, OrdersPanel and
 * OrderDetailPanel (UI tier); it calls OrderDAO (Database tier) and reuses CartController.
 *
 * Main business rule: the GUI is never trusted with money. At checkout the cart, the prices,
 * the voucher and the shipping fee are read and calculated again here, then OrderDAO saves
 * everything in ONE transaction.
 *
 * Java concepts shown: constants (public static final), static method, our own exceptions
 * (ShopException, and CheckoutException from the Database tier turned into ShopException),
 * file output with PrintWriter + try-with-resources (receipt), String formatting with printf.
 */
public class OrderController {

    /** The delivery time slots of a day. */
    public static final String[] DELIVERY_SLOTS = {
            "08:00-10:00", "10:00-12:00", "14:00-16:00", "16:00-18:00", "18:00-20:00"};

    /** How many days ahead a customer may choose. */
    public static final int MAX_DAYS_AHEAD = 7;

    private final OrderDAO orderDAO = new OrderDAO();                    // SQL for orders
    private final CartController cartController = new CartController();  // cart and money rules

    /**
     * Today and the next days that can be chosen for delivery (for the date combo box).
     *
     * @return today, tomorrow, ... up to MAX_DAYS_AHEAD days from now (8 dates)
     */
    public static ArrayList<LocalDate> getDeliveryDates() {
        ArrayList<LocalDate> dates = new ArrayList<>();
        // i = 0 is today, i = 7 is one week later
        for (int i = 0; i <= MAX_DAYS_AHEAD; i++) {
            dates.add(LocalDate.now().plusDays(i));
        }
        return dates;
    }

    /**
     * Turns the cart into an order. The prices are read again from the database,
     * the voucher is checked again and the totals are calculated here, never taken from the GUI.
     *
     * @param address     the chosen delivery address
     * @param date        the delivery day
     * @param slot        the delivery time slot
     * @param payment     the payment method
     * @param voucherCode code typed by the customer, or empty / null for none
     * @param note        note for the shop (may be empty)
     * @return the saved order, read back from the database
     * @throws ShopException if any input is missing or wrong, the cart is empty, the voucher cannot
     *                       be used, a product has not enough stock, or the database fails
     */
    public Order checkout(Address address, LocalDate date, String slot, PaymentMethod payment,
                          String voucherCode, String note) throws ShopException {
        // 1. only a logged-in customer may order
        Session.requireRole("CUSTOMER");
        // 2. check the inputs from the checkout window
        if (address == null) {
            // "please choose a delivery address"
            throw new ShopException("Vui lòng chọn địa chỉ giao hàng");
        }
        // the day must be between today and today + 7
        if (date == null || date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusDays(MAX_DAYS_AHEAD))) {
            // "the delivery day must be from today up to 7 days ahead"
            throw new ShopException("Ngày giao phải từ hôm nay đến " + MAX_DAYS_AHEAD + " ngày tới");
        }
        if (slot == null || payment == null) {
            // "please choose a time slot and a payment method"
            throw new ShopException("Vui lòng chọn khung giờ và cách thanh toán");
        }
        // 3. read the cart again from the database (current prices and stock)
        ArrayList<CartItem> cart = cartController.getItems();
        if (cart.isEmpty()) {
            // "the cart is empty"
            throw new ShopException("Giỏ hàng đang trống");
        }

        // 4. money: subtotal of the cart, discount 0 until a voucher is checked
        long subtotal = CartController.getSubtotal(cart);
        long discount = 0;
        // build the order; receiver, phone and address text are copied from the chosen address;
        // a blank note is saved as null, otherwise without extra spaces (ternary operator)
        Order order = new Order(Session.userId(), address.getReceiverName(), address.getPhone(),
                address.getFullAddress(), date, slot, payment, note == null || note.isBlank() ? null : note.trim());
        // 5. voucher: check it again and calculate the discount on the products that accept vouchers
        if (voucherCode != null && !voucherCode.isBlank()) {
            Voucher v = cartController.checkVoucher(voucherCode, cart);   // throws if it cannot be used
            discount = v.getDiscount(CartController.getVoucherBase(cart)); // polymorphism: percent or fixed
            order.setVoucherId(v.getVoucherId());
        }
        // 6. total = subtotal - discount + shipping fee (free from 300.000đ)
        order.setAmounts(subtotal, discount, CartController.getShippingFee(subtotal));
        if (payment.isOnline()) {
            order.setPaymentStatus("PAID");   // online payment is only simulated in this project
        }

        // 7. one OrderItem per cart line (name and price are copied)
        ArrayList<OrderItem> items = new ArrayList<>();
        for (CartItem c : cart) {
            items.add(new OrderItem(c));
        }
        // 8. save everything in one database transaction, then read the saved order back
        try {
            int id = orderDAO.placeOrder(order, items);
            return orderDAO.findById(id);
        } catch (CheckoutException e) {
            // not enough stock / voucher used up: the DAO message is already user-friendly
            throw new ShopException(e.getMessage());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The order history of the logged-in customer ("Đơn hàng của tôi" = "My orders").
     *
     * @return his or her orders, newest first
     * @throws ShopException if nobody is logged in or the database cannot be reached
     */
    public ArrayList<Order> getMyOrders() throws ShopException {
        try {
            // Session.userId() throws "please log in" when nobody is logged in
            return orderDAO.findByUser(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The products of an order (order detail screen).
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
     * The delivery timeline of an order (order detail screen).
     *
     * @param order the order
     * @return one step per status change, oldest first
     * @throws ShopException if the database cannot be reached
     */
    public ArrayList<OrderTracking> getTracking(Order order) throws ShopException {
        try {
            return orderDAO.getTracking(order.getOrderId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * A customer may cancel his or her own order while it is "Chờ xác nhận" or "Đã xác nhận"
     * ("waiting for confirmation" or "confirmed"), i.e. before the shop starts packing it.
     *
     * @param order the order to cancel
     * @throws ShopException if it is not the customer's own order, it is too late, or the database fails
     */
    public void cancel(Order order) throws ShopException {
        Session.requireRole("CUSTOMER");
        // a customer can only cancel his or her own order
        if (order.getUserId() != Session.userId()) {
            // "this is not your order"
            throw new ShopException("Đây không phải đơn hàng của bạn");
        }
        // only PENDING or CONFIRMED orders can still be cancelled by the customer
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            // "the order is <status>, it cannot be cancelled"
            throw new ShopException("Đơn hàng " + order.getStatus().getLabel().toLowerCase() + ", không thể hủy");
        }
        try {
            // OrderDAO gives the stock and the voucher use back and refunds a paid order
            // "Khách hàng hủy đơn" = "the customer cancelled the order"
            orderDAO.updateStatus(order, OrderStatus.CANCELLED, "Khách hàng hủy đơn");
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Writes a receipt of the order into a text file (Lecture 6: writing files).
     *
     * @param order the order
     * @param file  the .txt file chosen by the user in a JFileChooser
     * @throws ShopException if the file cannot be written or the items cannot be read
     */
    public void exportReceipt(Order order, File file) throws ShopException {
        ArrayList<OrderItem> items = getItems(order);
        // try-with-resources closes the file at the end; UTF-8 so the Vietnamese letters are kept;
        // "true" = auto-flush after every println
        try (PrintWriter out = new PrintWriter(new FileOutputStream(file), true, StandardCharsets.UTF_8)) {
            // header: order code, order time, receiver, address, delivery time
            // ("HÓA ĐƠN" = receipt, "Ngày đặt" = ordered on, "Người nhận" = receiver,
            //  "Địa chỉ" = address, "Giao lúc" = delivery at)
            out.println("FRESHLINK - HÓA ĐƠN " + order.getOrderCode());
            out.println("Ngày đặt:   " + Format.dateTime(order.getCreatedAt()));
            out.println("Người nhận: " + order.getReceiverName() + " - " + order.getReceiverPhone());
            out.println("Địa chỉ:    " + order.getDeliveryAddress());
            out.println("Giao lúc:   " + Format.date(order.getDeliveryDate()) + " " + order.getDeliverySlot());
            out.println("----------------------------------------------------------");
            // one line per product: name (left-aligned, 32 chars), quantity, unit price, line total
            for (OrderItem i : items) {
                out.printf("%-32s %3d x %10s = %12s%n", i.getProductName(), i.getQuantity(),
                        Format.money(i.getUnitPrice()), Format.money(i.getLineTotal()));
            }
            out.println("----------------------------------------------------------");
            // money summary: subtotal, discount, shipping fee, TOTAL
            // ("Tạm tính" = subtotal, "Giảm giá" = discount, "Phí giao hàng" = shipping fee, "TỔNG CỘNG" = total)
            out.printf("%-45s %12s%n", "Tạm tính", Format.money(order.getSubtotal()));
            out.printf("%-45s %12s%n", "Giảm giá", "-" + Format.money(order.getDiscount()));
            out.printf("%-45s %12s%n", "Phí giao hàng", Format.money(order.getShippingFee()));
            out.printf("%-45s %12s%n", "TỔNG CỘNG", Format.money(order.getTotal()));
            // payment method and status, order status ("Thanh toán" = payment, "Trạng thái" = status)
            out.println("Thanh toán: " + order.getPaymentMethod().getLabel() + " (" + order.getPaymentStatus() + ")");
            out.println("Trạng thái: " + order.getStatus().getLabel());
        } catch (IOException e) {
            // "Không ghi được tệp" = "the file cannot be written"
            throw new ShopException("Không ghi được tệp: " + e.getMessage(), e);
        }
    }
}
