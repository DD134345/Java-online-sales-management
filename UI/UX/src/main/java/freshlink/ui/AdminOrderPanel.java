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

/** Admin: all orders, filter by status, move to the next step, cancel, give to a shipper. */
public class AdminOrderPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();
    private final OrderController orderController = new OrderController();
    private final JComboBox<Object> filterBox = new JComboBox<>();
    private final JTable table = UI.table("Mã đơn", "Khách nhận", "Giao ngày", "Khung giờ", "Tổng tiền",
            "Thanh toán", "Trạng thái", "Shipper");
    private final OrderDetailPanel detail = new OrderDetailPanel();
    private final JComboBox<User> shipperBox = new JComboBox<>();
    private final JButton nextButton = UI.button("Chuyển bước tiếp theo");
    private ArrayList<Order> orders = new ArrayList<>();
    private ArrayList<User> shippers = new ArrayList<>();

    public AdminOrderPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        filterBox.addItem("Tất cả đơn hàng");
        for (OrderStatus s : OrderStatus.values()) {   // values() of the enum (Lecture 6)
            filterBox.addItem(s);
        }
        filterBox.addActionListener(e -> refresh());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Quản lý đơn hàng"));
        top.add(new JLabel("    Lọc:"));
        top.add(filterBox);

        UI.widths(table, 75, 130, 85, 95, 90, 95, 105, 110);
        UI.highlight(table, 4);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });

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

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, UI.scroll(table), detail);
        split.setDividerLocation(720);
        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        Object f = filterBox.getSelectedItem();
        OrderStatus status = (f instanceof OrderStatus) ? (OrderStatus) f : null;
        try {
            orders = adminController.getOrders(status);
            shippers = adminController.getShippers();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        shipperBox.removeAllItems();
        for (User s : shippers) {
            shipperBox.addItem(s);
        }
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            UI.model(table).addRow(new Object[] {o.getOrderCode(), o.getReceiverName(),
                    Format.date(o.getDeliveryDate()), o.getDeliverySlot(), Format.money(o.getTotal()),
                    o.getPaymentMethod().name(), o.getStatus().getLabel(), shipperName(o.getShipperId())});
        }
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    private String shipperName(Integer id) {
        if (id == null) {
            return "—";
        }
        for (User s : shippers) {
            if (s.getUserId() == id) {
                return s.getFullName();
            }
        }
        return "#" + id;
    }

    private Order selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một đơn hàng");
            return null;
        }
        return orders.get(row);
    }

    private void showSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        Order o = orders.get(row);
        OrderStatus next = o.getStatus().next();
        nextButton.setText(next == null ? "Đã kết thúc" : "→ " + next.getLabel());
        nextButton.setEnabled(next != null);
        try {
            detail.show(o, orderController.getItems(o), orderController.getTracking(o));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void nextStep() {
        Order o = selected();
        if (o == null) {
            return;
        }
        try {
            OrderStatus s = adminController.moveToNextStep(o);
            refreshKeeping(o, "Đơn " + o.getOrderCode() + ": " + s.getLabel());
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void cancel() {
        Order o = selected();
        if (o == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Lý do hủy đơn " + o.getOrderCode() + ":", "Hết hàng");
        if (reason == null) {
            return;
        }
        try {
            adminController.cancelOrder(o, reason);
            refreshKeeping(o, "Đã hủy đơn " + o.getOrderCode());
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void assign() {
        Order o = selected();
        User s = (User) shipperBox.getSelectedItem();
        if (o == null || s == null) {
            return;
        }
        try {
            adminController.assignShipper(o, s);
            refreshKeeping(o, "Đã giao đơn " + o.getOrderCode() + " cho " + s.getFullName());
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** Reloads the table and selects the same order again. */
    private void refreshKeeping(Order o, String message) {
        refresh();
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i).getOrderId() == o.getOrderId()) {
                table.setRowSelectionInterval(i, i);
            }
        }
        UI.info(this, message);
    }
}
