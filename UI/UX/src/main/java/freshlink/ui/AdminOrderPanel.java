package freshlink.ui;

import freshlink.controller.AdminController;
import freshlink.controller.Format;
import freshlink.controller.OrderController;
import freshlink.controller.ShopException;
import freshlink.database.model.Order;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.User;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;

/**
 * Admin: all orders, filter by status, move to the next step, cancel, give to a shipper.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. The tab "Đơn hàng" ("Orders") of the admin
 * main window. It calls AdminController (orders, steps, cancel, shippers) and OrderController
 * (items and tracking for the detail panel).
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - a JComboBox&lt;Object&gt; holding a String ("all orders") followed by the enum constants
 *   OrderStatus.values(); instanceof tells which kind of item was chosen;
 * - composition: an OrderDetailPanel on the right of a JSplitPane;
 * - the "next step" button text changes with the selected order (e.g. "→ Đang giao").
 */
public class AdminOrderPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();   // admin actions
    private final OrderController orderController = new OrderController();   // items + tracking
    private final JComboBox<Object> filterBox = new JComboBox<>();           // status filter
    // columns: order code, receiver, delivery day, time slot, total, payment, status, shipper
    private final JTable table = UI.table("Mã đơn", "Khách nhận", "Giao ngày", "Khung giờ", "Tổng tiền",
            "Thanh toán", "Trạng thái", "Shipper");
    private final OrderDetailPanel detail = new OrderDetailPanel();   // right side
    private final JComboBox<User> shipperBox = new JComboBox<>();     // shippers to choose from
    private final JButton nextButton = UI.button("Chuyển bước tiếp theo");   // "move to the next step"
    // row i of the table = orders.get(i)
    private ArrayList<Order> orders = new ArrayList<>();
    // the active shippers (also used to show shipper names in the table)
    private ArrayList<User> shippers = new ArrayList<>();

    /** Builds the screen: filter on top, order table | details in the middle, actions at the bottom. */
    public AdminOrderPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // ---- filter: first "Tất cả đơn hàng" (all orders), then one item per status ----
        filterBox.addItem("Tất cả đơn hàng");
        for (OrderStatus s : OrderStatus.values()) {   // values() of the enum (Lecture 6)
            filterBox.addItem(s);
        }
        // choosing another filter reloads the table
        filterBox.addActionListener(e -> refresh());
        // top bar: title "Quản lý đơn hàng" (order management) + "Lọc:" (filter)
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Quản lý đơn hàng"));
        top.add(new JLabel("    Lọc:"));
        top.add(filterBox);

        // column widths; the total (column 4) in bold orange
        UI.widths(table, 75, 130, 85, 95, 90, 95, 105, 110);
        UI.highlight(table, 4);
        // a new selection shows the order on the right
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });

        // ---- buttons: "Hủy đơn" (cancel), "Giao cho shipper" (assign to shipper), next step ----
        JButton cancelButton = UI.plainButton("Hủy đơn");
        JButton assignButton = UI.plainButton("Giao cho shipper");
        nextButton.addActionListener(e -> nextStep());
        cancelButton.addActionListener(e -> cancel());
        assignButton.addActionListener(e -> assign());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(new JLabel("Shipper:"));
        buttons.add(shipperBox);
        buttons.add(assignButton);
        buttons.add(cancelButton);
        buttons.add(nextButton);

        // split pane: table (left, 720 px) and details (right)
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, UI.scroll(table), detail);
        split.setDividerLocation(720);
        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: reloads the orders (with the chosen filter) and the list of shippers. */
    @Override
    public void refresh() {
        // the filter item is either the String "all orders" or an OrderStatus;
        // instanceof + cast gets the status, null means "no filter"
        Object f = filterBox.getSelectedItem();
        OrderStatus status = (f instanceof OrderStatus) ? (OrderStatus) f : null;
        try {
            orders = adminController.getOrders(status);
            shippers = adminController.getShippers();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // refill the shipper combo box (shows User.toString() = "name (username)")
        shipperBox.removeAllItems();
        for (User s : shippers) {
            shipperBox.addItem(s);
        }
        // rebuild the table; payment column shows the enum name (COD, MOMO ...)
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            UI.model(table).addRow(new Object[] {o.getOrderCode(), o.getReceiverName(),
                    Format.date(o.getDeliveryDate()), o.getDeliverySlot(), Format.money(o.getTotal()),
                    o.getPaymentMethod().name(), o.getStatus().getLabel(), shipperName(o.getShipperId())});
        }
        // select the first order, or empty the details if the list is empty
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    /**
     * The name of the shipper with this id, for the "Shipper" column.
     *
     * @param id shipper id, or null when nobody is assigned
     * @return "—" for no shipper, the full name, or "#id" if the shipper is no longer in the list (locked)
     */
    private String shipperName(Integer id) {
        if (id == null) {
            return "—";
        }
        // linear search in the shipper list (auto-unboxing compares the Integer with an int)
        for (User s : shippers) {
            if (s.getUserId() == id) {
                return s.getFullName();
            }
        }
        return "#" + id;
    }

    /**
     * The order of the selected row; shows "please select an order" if none.
     *
     * @return the selected order, or null
     */
    private Order selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một đơn hàng");
            return null;
        }
        return orders.get(row);
    }

    /** Shows the selected order on the right and sets the text of the next-step button. */
    private void showSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        Order o = orders.get(row);
        // the enum knows the next step; finished orders get "Đã kết thúc" (finished) and a disabled button
        OrderStatus next = o.getStatus().next();
        nextButton.setText(next == null ? "Đã kết thúc" : "→ " + next.getLabel());
        nextButton.setEnabled(next != null);
        // items and timeline from the Controller
        try {
            detail.show(o, orderController.getItems(o), orderController.getTracking(o));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** The next-step button: the Controller moves the order one step forward. */
    private void nextStep() {
        Order o = selected();
        if (o == null) {
            return;
        }
        try {
            OrderStatus s = adminController.moveToNextStep(o);
            // message "Đơn FL...: <new status>" and keep the same order selected
            refreshKeeping(o, "Đơn " + o.getOrderCode() + ": " + s.getLabel());
        } catch (ShopException e) {
            // e.g. no shipper yet before "Đang giao"
            UI.error(this, e);
        }
    }

    /** "Hủy đơn": asks the reason and lets the Controller cancel the order. */
    private void cancel() {
        Order o = selected();
        if (o == null) {
            return;
        }
        // "Lý do hủy đơn ..." = "reason for cancelling order ...", suggested "Hết hàng" (out of stock)
        String reason = JOptionPane.showInputDialog(this, "Lý do hủy đơn " + o.getOrderCode() + ":", "Hết hàng");
        // null = Cancel was pressed
        if (reason == null) {
            return;
        }
        try {
            adminController.cancelOrder(o, reason);
            refreshKeeping(o, "Đã hủy đơn " + o.getOrderCode());   // "order ... cancelled"
        } catch (ShopException e) {
            // e.g. the order already left the shop
            UI.error(this, e);
        }
    }

    /** "Giao cho shipper": gives the selected order to the shipper chosen in the combo box. */
    private void assign() {
        Order o = selected();
        User s = (User) shipperBox.getSelectedItem();
        if (o == null || s == null) {
            return;
        }
        try {
            adminController.assignShipper(o, s);
            // "Đã giao đơn ... cho ..." = "order ... given to ..."
            refreshKeeping(o, "Đã giao đơn " + o.getOrderCode() + " cho " + s.getFullName());
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /**
     * Reloads the table and selects the same order again.
     *
     * @param o       the order to select again (found by id, because the objects are new after reload)
     * @param message information shown to the admin afterwards
     */
    private void refreshKeeping(Order o, String message) {
        refresh();
        // find the row with the same order id
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i).getOrderId() == o.getOrderId()) {
                table.setRowSelectionInterval(i, i);
            }
        }
        UI.info(this, message);
    }
}
