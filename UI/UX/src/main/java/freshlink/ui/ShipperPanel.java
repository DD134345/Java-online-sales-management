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

/** Shipper: the orders to deliver; "Đã lấy hàng", "Đã giao", "Giao thất bại". */
public class ShipperPanel extends JPanel implements Refreshable {

    private final ShipperController shipperController = new ShipperController();
    private final OrderController orderController = new OrderController();
    private final JTable table = UI.table("Mã đơn", "Người nhận", "Điện thoại", "Giao ngày", "Khung giờ",
            "Thu tiền", "Trạng thái");
    private final OrderDetailPanel detail = new OrderDetailPanel();
    private ArrayList<Order> orders = new ArrayList<>();

    public ShipperPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        UI.widths(table, 80, 150, 100, 90, 100, 100, 100);
        UI.highlight(table, 5);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Order o = orders.get(table.getSelectedRow());
                try {
                    detail.show(o, shipperController.getItems(o), orderController.getTracking(o));
                } catch (ShopException ex) {
                    UI.error(this, ex);
                }
            }
        });
        JButton pickUp = UI.plainButton("Đã lấy hàng");
        JButton delivered = UI.button("Đã giao thành công");
        JButton failed = UI.plainButton("Giao thất bại");
        pickUp.addActionListener(e -> act(1));
        delivered.addActionListener(e -> act(2));
        failed.addActionListener(e -> act(3));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(failed);
        buttons.add(pickUp);
        buttons.add(delivered);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Đơn cần giao"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, detail);
        split.setDividerLocation(660);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            orders = shipperController.getMyDeliveries();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            // a COD order: the shipper collects the money; online: already paid
            String collect = o.getPaymentStatus().equals("PAID") ? "Đã thanh toán" : Format.money(o.getTotal());
            UI.model(table).addRow(new Object[] {o.getOrderCode(), o.getReceiverName(), o.getReceiverPhone(),
                    Format.date(o.getDeliveryDate()), o.getDeliverySlot(), collect, o.getStatus().getLabel()});
        }
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    /** 1 = picked up, 2 = delivered, 3 = failed. */
    private void act(int action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một đơn");
            return;
        }
        Order o = orders.get(row);
        try {
            if (action == 1) {
                shipperController.pickUp(o);
            } else if (action == 2) {
                shipperController.delivered(o);
                UI.info(this, "Đã giao đơn " + o.getOrderCode());
            } else {
                String reason = JOptionPane.showInputDialog(this, "Lý do giao thất bại:", "Khách không nghe máy");
                if (reason == null) {
                    return;
                }
                shipperController.failed(o, reason);
            }
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
