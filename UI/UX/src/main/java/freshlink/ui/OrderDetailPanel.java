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

/** Shows one order: receiver, items and the delivery timeline. Used by the customer, admin and shipper screens. */
public class OrderDetailPanel extends JPanel {

    private final JLabel header = new JLabel(" ");
    private final JTable itemTable = UI.table("Sản phẩm", "Đơn giá", "SL", "Thành tiền");
    private final JTextArea timeline = new JTextArea(7, 30);

    public OrderDetailPanel() {
        super(new BorderLayout(0, 6));
        UI.widths(itemTable, 230, 90, 40, 100);
        UI.alignRight(itemTable, 1, 2, 3);
        timeline.setEditable(false);
        timeline.setLineWrap(true);
        timeline.setWrapStyleWord(true);
        header.setBorder(UI.padding(6));
        timeline.setFont(UI.font(java.awt.Font.PLAIN, 13));
        JPanel center = new JPanel(new GridLayout(2, 1, 0, 6));
        JPanel items = new JPanel(new BorderLayout());
        items.setBorder(UI.titled("Sản phẩm"));
        items.add(UI.scroll(itemTable));
        JPanel track = new JPanel(new BorderLayout());
        track.setBorder(UI.titled("Theo dõi đơn hàng"));
        track.add(UI.scroll(timeline));
        center.add(items);
        center.add(track);
        add(header, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    public void show(Order o, ArrayList<OrderItem> items, ArrayList<OrderTracking> tracking) {
        header.setText("<html><b>" + o.getOrderCode() + "</b> - " + o.getStatus().getLabel()
                + "<br>" + o.getReceiverName() + " - " + o.getReceiverPhone()
                + "<br>" + o.getDeliveryAddress()
                + "<br>Giao " + Format.date(o.getDeliveryDate()) + ", " + o.getDeliverySlot()
                + "<br>Tạm tính " + Format.money(o.getSubtotal()) + " - giảm " + Format.money(o.getDiscount())
                + " + phí giao " + Format.money(o.getShippingFee())
                + " = <b><font color='#E8590C'>" + Format.money(o.getTotal()) + "</font></b>"
                + "<br>" + o.getPaymentMethod().getLabel() + " (" + paymentText(o.getPaymentStatus()) + ")"
                + (o.getNote() == null ? "" : "<br>Ghi chú: " + o.getNote()) + "</html>");
        UI.model(itemTable).setRowCount(0);
        for (OrderItem i : items) {
            UI.model(itemTable).addRow(new Object[] {i.getProductName(), Format.money(i.getUnitPrice()),
                    i.getQuantity(), Format.money(i.getLineTotal())});
        }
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
        OrderStatus next = o.getStatus().next();
        while (next != null) {   // the steps that are still to come
            text.append("○  ").append(next.getLabel()).append('\n');
            next = next.next();
        }
        timeline.setText(text.toString());
    }

    public void clear() {
        header.setText(" ");
        UI.model(itemTable).setRowCount(0);
        timeline.setText("");
    }

    public static String paymentText(String status) {
        switch (status) {
            case "PAID":     return "đã thanh toán";
            case "REFUNDED": return "đã hoàn tiền";
            default:         return "chưa thanh toán";
        }
    }
}
