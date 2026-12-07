package freshlink.ui;

import freshlink.controller.Format;
import freshlink.controller.OrderController;
import freshlink.controller.ShipperController;
import freshlink.controller.ShopException;
import freshlink.database.model.Order;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;

/**
 * Shipper: the orders to deliver; "Đã lấy hàng", "Đã giao", "Giao thất bại"
 * ("picked up", "delivered", "delivery failed").
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. This is the only tab of a shipper's main
 * window. It calls ShipperController (role and ownership checks, status steps) and
 * OrderController (tracking timeline), never the Database tier directly.
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - JSplitPane: order list on the left, OrderDetailPanel (another JPanel of ours) on the right;
 * - a ListSelectionListener (lambda) that shows the details when a row is selected;
 * - JOptionPane.showInputDialog to ask the reason of a failed delivery.
 */
public class ShipperPanel extends JPanel implements Refreshable {

    private final ShipperController shipperController = new ShipperController();   // delivery rules
    private final OrderController orderController = new OrderController();         // tracking timeline
    // columns: order code, receiver, phone, delivery day, time slot, money to collect, status
    private final JTable table = UI.table("Mã đơn", "Người nhận", "Điện thoại", "Giao ngày", "Khung giờ",
            "Thu tiền", "Trạng thái");
    private final OrderDetailPanel detail = new OrderDetailPanel();   // right side: items + timeline
    // the orders shown: row i of the table = orders.get(i)
    private ArrayList<Order> orders = new ArrayList<>();

    /** Builds the screen: split pane (list | details) and the three action buttons at the bottom. */
    public ShipperPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // column widths; column 5 ("money to collect") in bold orange
        UI.widths(table, 80, 150, 100, 90, 100, 100, 100);
        UI.highlight(table, 5);
        // when the selected row changes, show that order on the right
        table.getSelectionModel().addListSelectionListener(e -> {
            // getValueIsAdjusting() is true while the mouse is still moving: wait for the final choice
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Order o = orders.get(table.getSelectedRow());
                try {
                    detail.show(o, shipperController.getItems(o), orderController.getTracking(o));
                } catch (ShopException ex) {
                    UI.error(this, ex);
                }
            }
        });
        // ---- the three buttons: picked up, delivered successfully, delivery failed ----
        JButton pickUp = UI.plainButton("Đã lấy hàng");
        JButton delivered = UI.button("Đã giao thành công");
        JButton failed = UI.plainButton("Giao thất bại");
        // one method act(...) for all three; the number says which action
        pickUp.addActionListener(e -> act(1));
        delivered.addActionListener(e -> act(2));
        failed.addActionListener(e -> act(3));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(failed);
        buttons.add(pickUp);
        buttons.add(delivered);

        // ---- left side: title "Đơn cần giao" (orders to deliver) + table ----
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Đơn cần giao"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        // split pane: left list, right details; the divider starts 660 px from the left
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, detail);
        split.setDividerLocation(660);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: reloads the shipper's open orders and selects the first one. */
    @Override
    public void refresh() {
        // ask the Controller for this shipper's deliveries
        try {
            orders = shipperController.getMyDeliveries();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // rebuild the table
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            // a COD order: the shipper collects the money; online: already paid
            // ("Đã thanh toán" = already paid)
            String collect = o.getPaymentStatus().equals("PAID") ? "Đã thanh toán" : Format.money(o.getTotal());
            UI.model(table).addRow(new Object[] {o.getOrderCode(), o.getReceiverName(), o.getReceiverPhone(),
                    Format.date(o.getDeliveryDate()), o.getDeliverySlot(), collect, o.getStatus().getLabel()});
        }
        // select the first row (this fires the listener and fills the details); no orders -> empty details
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    /**
     * Runs one of the three shipper actions on the selected order.
     *
     * @param action 1 = picked up, 2 = delivered, 3 = failed
     */
    private void act(int action) {
        int row = table.getSelectedRow();
        // nothing selected -> "please select an order"
        if (row < 0) {
            UI.info(this, "Hãy chọn một đơn");
            return;
        }
        Order o = orders.get(row);
        try {
            if (action == 1) {
                // picked up -> status SHIPPING
                shipperController.pickUp(o);
            } else if (action == 2) {
                // delivered -> status DELIVERED; message "order ... delivered"
                shipperController.delivered(o);
                UI.info(this, "Đã giao đơn " + o.getOrderCode());
            } else {
                // failed: ask the reason ("Lý do giao thất bại" = reason of the failed delivery),
                // with a suggested text ("Khách không nghe máy" = the customer does not answer the phone)
                String reason = JOptionPane.showInputDialog(this, "Lý do giao thất bại:", "Khách không nghe máy");
                // null = the shipper pressed Cancel: do nothing
                if (reason == null) {
                    return;
                }
                shipperController.failed(o, reason);
            }
            // show the new state of the list
            refresh();
        } catch (ShopException e) {
            // the Controller refused the step (wrong order, wrong status, no reason)
            UI.error(this, e);
        }
    }
}
