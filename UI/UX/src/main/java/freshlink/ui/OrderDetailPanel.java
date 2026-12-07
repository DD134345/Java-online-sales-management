package freshlink.ui;

import freshlink.controller.Format;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.OrderTracking;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;

/**
 * Shows one order: receiver, items and the delivery timeline. Used by the customer, admin and shipper screens.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. This panel does not call any Controller
 * itself: the screen that contains it (OrdersPanel, AdminOrderPanel, ShipperPanel) loads the data
 * through its Controller and passes the objects to show(...). Writing it once and reusing it in
 * three screens is an example of code reuse by composition (the other panels HAVE an OrderDetailPanel).
 *
 * Swing concepts shown: extends JPanel; BorderLayout + GridLayout; a JLabel with simple HTML for
 * several lines of formatted text; a read-only JTextArea; StringBuilder to build the timeline text.
 */
public class OrderDetailPanel extends JPanel {

    private final JLabel header = new JLabel(" ");   // order summary at the top (HTML text)
    // order lines; columns: product, unit price, quantity ("SL"), line total
    private final JTable itemTable = UI.table("Sản phẩm", "Đơn giá", "SL", "Thành tiền");
    private final JTextArea timeline = new JTextArea(7, 30);   // delivery timeline, 7 rows x 30 columns

    /** Builds the panel: header on top; items table and timeline below it, one above the other. */
    public OrderDetailPanel() {
        super(new BorderLayout(0, 6));
        // item table: column widths, numbers aligned right
        UI.widths(itemTable, 230, 90, 40, 100);
        UI.alignRight(itemTable, 1, 2, 3);
        // the timeline is read-only and wraps long lines at word boundaries
        timeline.setEditable(false);
        timeline.setLineWrap(true);
        timeline.setWrapStyleWord(true);
        header.setBorder(UI.padding(6));
        timeline.setFont(UI.font(java.awt.Font.PLAIN, 13));
        // GridLayout(2, 1): two rows of equal height, 6 px gap
        JPanel center = new JPanel(new GridLayout(2, 1, 0, 6));
        // box "Sản phẩm" (Products) with the item table
        JPanel items = new JPanel(new BorderLayout());
        items.setBorder(UI.titled("Sản phẩm"));
        items.add(UI.scroll(itemTable));
        // box "Theo dõi đơn hàng" (Order tracking) with the timeline
        JPanel track = new JPanel(new BorderLayout());
        track.setBorder(UI.titled("Theo dõi đơn hàng"));
        track.add(UI.scroll(timeline));
        center.add(items);
        center.add(track);
        add(header, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    /**
     * Shows an order in the panel.
     *
     * @param o        the order (summary in the header)
     * @param items    its products
     * @param tracking its status changes, oldest first
     */
    public void show(Order o, ArrayList<OrderItem> items, ArrayList<OrderTracking> tracking) {
        // ---- header: a JLabel understands simple HTML, <br> = new line, <b> = bold ----
        // lines: code + status / receiver + phone / address / "Giao" (delivery) day + slot /
        // "Tạm tính" (subtotal) - "giảm" (discount) + "phí giao" (shipping) = total in orange /
        // payment method + payment status / "Ghi chú" (note) only if there is one
        header.setText("<html><b>" + o.getOrderCode() + "</b> - " + o.getStatus().getLabel()
                + "<br>" + o.getReceiverName() + " - " + o.getReceiverPhone()
                + "<br>" + o.getDeliveryAddress()
                + "<br>Giao " + Format.date(o.getDeliveryDate()) + ", " + o.getDeliverySlot()
                + "<br>Tạm tính " + Format.money(o.getSubtotal()) + " - giảm " + Format.money(o.getDiscount())
                + " + phí giao " + Format.money(o.getShippingFee())
                + " = <b><font color='#E8590C'>" + Format.money(o.getTotal()) + "</font></b>"
                + "<br>" + o.getPaymentMethod().getLabel() + " (" + paymentText(o.getPaymentStatus()) + ")"
                + (o.getNote() == null ? "" : "<br>Ghi chú: " + o.getNote()) + "</html>");
        // ---- item table: empty it, then one row per product ----
        UI.model(itemTable).setRowCount(0);
        for (OrderItem i : items) {
            UI.model(itemTable).addRow(new Object[] {i.getProductName(), Format.money(i.getUnitPrice()),
                    i.getQuantity(), Format.money(i.getLineTotal())});
        }
        // ---- timeline: steps already done ("●", or "×" for a cancellation) with time and note ----
        // StringBuilder is used because many small strings are joined (faster than + in a loop)
        StringBuilder text = new StringBuilder();
        for (OrderTracking t : tracking) {
            text.append(t.getStatus() == OrderStatus.CANCELLED ? "×  " : "●  ")
                    .append(Format.dateTime(t.getCreatedAt())).append("  ")
                    .append(t.getStatus().getLabel());
            if (t.getNote() != null) {
                text.append(" - ").append(t.getNote());
            }
            text.append('\n');
        }
        // then the steps still to come, as empty circles "○", by following next() until null
        OrderStatus next = o.getStatus().next();
        while (next != null) {   // the steps that are still to come
            text.append("○  ").append(next.getLabel()).append('\n');
            next = next.next();
        }
        timeline.setText(text.toString());
    }

    /** Empties the panel (when no order is selected). */
    public void clear() {
        header.setText(" ");
        UI.model(itemTable).setRowCount(0);
        timeline.setText("");
    }

    /**
     * Translates the payment status code into Vietnamese for the screen.
     *
     * @param status "PAID", "REFUNDED" or "UNPAID"
     * @return "đã thanh toán" (paid), "đã hoàn tiền" (refunded) or "chưa thanh toán" (not paid yet)
     */
    public static String paymentText(String status) {
        // switch on a String (allowed since Java 7)
        switch (status) {
            case "PAID":     return "đã thanh toán";
            case "REFUNDED": return "đã hoàn tiền";
            default:         return "chưa thanh toán";
        }
    }
}
