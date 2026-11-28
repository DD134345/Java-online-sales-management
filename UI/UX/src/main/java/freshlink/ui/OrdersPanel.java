package freshlink.ui;

import freshlink.controller.Format;
import freshlink.controller.OrderController;
import freshlink.controller.ProductController;
import freshlink.controller.ShopException;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.Product;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.util.ArrayList;

/** The customer's orders: history, details and tracking, cancel, receipt, review. */
public class OrdersPanel extends JPanel implements Refreshable {

    private final OrderController orderController = new OrderController();
    private final ProductController productController = new ProductController();
    private final JTable table = UI.table("Mã đơn", "Ngày đặt", "Giao ngày", "Tổng tiền", "Trạng thái");
    private final OrderDetailPanel detail = new OrderDetailPanel();
    private ArrayList<Order> orders = new ArrayList<>();

    public OrdersPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        UI.widths(table, 90, 130, 100, 100, 120);
        UI.highlight(table, 3);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });

        JButton cancel = UI.plainButton("Hủy đơn");
        JButton receipt = UI.plainButton("Lưu hóa đơn (.txt)");
        JButton review = UI.button("Đánh giá sản phẩm");
        cancel.addActionListener(e -> cancel());
        receipt.addActionListener(e -> saveReceipt());
        review.addActionListener(e -> review());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(receipt);
        buttons.add(review);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Đơn hàng của tôi"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, detail);
        split.setDividerLocation(560);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            orders = orderController.getMyOrders();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            UI.model(table).addRow(new Object[] {o.getOrderCode(), Format.dateTime(o.getCreatedAt()),
                    Format.date(o.getDeliveryDate()), Format.money(o.getTotal()), o.getStatus().getLabel()});
        }
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    private Order selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : orders.get(row);
    }

    private void showSelected() {
        Order o = selected();
        if (o == null) {
            return;
        }
        try {
            detail.show(o, orderController.getItems(o), orderController.getTracking(o));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void cancel() {
        Order o = selected();
        if (o == null || !UI.confirm(this, "Hủy đơn " + o.getOrderCode() + "?")) {
            return;
        }
        try {
            orderController.cancel(o);
            UI.info(this, "Đã hủy đơn " + o.getOrderCode());
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void saveReceipt() {
        Order o = selected();
        if (o == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("HoaDon_" + o.getOrderCode() + ".txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                orderController.exportReceipt(o, chooser.getSelectedFile());
                UI.info(this, "Đã lưu " + chooser.getSelectedFile().getName());
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }

    /** Lets the customer choose a product of the selected order and opens its page to write a review. */
    private void review() {
        Order o = selected();
        if (o == null) {
            return;
        }
        try {
            ArrayList<OrderItem> items = orderController.getItems(o);
            String[] names = new String[items.size()];
            for (int i = 0; i < items.size(); i++) {
                names[i] = items.get(i).getProductName();
            }
            Object choice = JOptionPane.showInputDialog(this, "Chọn sản phẩm muốn đánh giá:", "Đánh giá",
                    JOptionPane.QUESTION_MESSAGE, null, names, names.length > 0 ? names[0] : null);
            for (OrderItem item : items) {
                if (item.getProductName().equals(choice)) {
                    Product p = productController.getProduct(item.getProductId());
                    if (!productController.canReview(p)) {
                        UI.info(this, "Bạn chỉ đánh giá được sản phẩm của đơn đã giao, mỗi sản phẩm một lần.");
                    }
                    new ProductDialog((JFrame) SwingUtilities.getWindowAncestor(this), p).setVisible(true);
                    return;
                }
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
