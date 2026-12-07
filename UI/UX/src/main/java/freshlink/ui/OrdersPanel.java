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

/**
 * The customer's orders: history, details and tracking, cancel, receipt, review.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. The tab "Đơn hàng của tôi" ("My orders")
 * of the customer's main window. It calls OrderController (history, items, tracking, cancel,
 * receipt) and ProductController (review), never the Database tier.
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - composition: it contains an OrderDetailPanel on the right side of a JSplitPane;
 * - JFileChooser to choose where the receipt file is saved;
 * - JOptionPane.showInputDialog with a list of choices;
 * - SwingUtilities.getWindowAncestor to find the main window that contains this panel.
 */
public class OrdersPanel extends JPanel implements Refreshable {

    private final OrderController orderController = new OrderController();       // orders
    private final ProductController productController = new ProductController(); // reviews
    // columns: order code, ordered on, delivery day, total, status
    private final JTable table = UI.table("Mã đơn", "Ngày đặt", "Giao ngày", "Tổng tiền", "Trạng thái");
    private final OrderDetailPanel detail = new OrderDetailPanel();   // details of the selected order
    // the orders of the table: row i = orders.get(i)
    private ArrayList<Order> orders = new ArrayList<>();

    /** Builds the screen: order list | details, and the action buttons at the bottom. */
    public OrdersPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // column widths; the total (column 3) in bold orange
        UI.widths(table, 90, 130, 100, 100, 120);
        UI.highlight(table, 3);
        // show the details when the selected row changes (after the selection has finished)
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });

        // ---- buttons: "Hủy đơn" (cancel order), "Lưu hóa đơn" (save receipt), "Đánh giá sản phẩm" (review) ----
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

        // ---- left: title "Đơn hàng của tôi" (My orders) + table; right: details ----
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Đơn hàng của tôi"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, detail);
        split.setDividerLocation(560);
        add(split, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: reloads the order history and selects the newest order. */
    @Override
    public void refresh() {
        // ask the Controller for the logged-in customer's orders
        try {
            orders = orderController.getMyOrders();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // rebuild the table
        UI.model(table).setRowCount(0);
        for (Order o : orders) {
            UI.model(table).addRow(new Object[] {o.getOrderCode(), Format.dateTime(o.getCreatedAt()),
                    Format.date(o.getDeliveryDate()), Format.money(o.getTotal()), o.getStatus().getLabel()});
        }
        // select the first (newest) order, or empty the details when there are no orders
        if (!orders.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.clear();
        }
    }

    /**
     * The order of the selected row.
     *
     * @return the selected order, or null if no row is selected
     */
    private Order selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : orders.get(row);
    }

    /** Loads the items and the timeline of the selected order and shows them on the right. */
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

    /** "Hủy đơn": asks for confirmation, then the Controller cancels the order if it is still allowed. */
    private void cancel() {
        Order o = selected();
        // stop if nothing is selected or the customer answers "No" to "Cancel order ...?"
        if (o == null || !UI.confirm(this, "Hủy đơn " + o.getOrderCode() + "?")) {
            return;
        }
        try {
            orderController.cancel(o);
            // "Đã hủy đơn ..." = "order ... cancelled"
            UI.info(this, "Đã hủy đơn " + o.getOrderCode());
            refresh();
        } catch (ShopException e) {
            // e.g. the order is already being packed or delivered
            UI.error(this, e);
        }
    }

    /** "Lưu hóa đơn": the customer chooses a file and the Controller writes the receipt into it. */
    private void saveReceipt() {
        Order o = selected();
        if (o == null) {
            return;
        }
        // file chooser with a suggested name, e.g. HoaDon_FL000003.txt ("HoaDon" = receipt)
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("HoaDon_" + o.getOrderCode() + ".txt"));
        // APPROVE_OPTION = the user pressed Save (not Cancel)
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                orderController.exportReceipt(o, chooser.getSelectedFile());
                // "Đã lưu ..." = "saved ..."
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
            // the product names of the order, for the choice list
            ArrayList<OrderItem> items = orderController.getItems(o);
            String[] names = new String[items.size()];
            for (int i = 0; i < items.size(); i++) {
                names[i] = items.get(i).getProductName();
            }
            // dialog with a drop-down list: "Chọn sản phẩm muốn đánh giá" = "choose the product to review";
            // it returns the chosen name, or null if the customer cancelled
            Object choice = JOptionPane.showInputDialog(this, "Chọn sản phẩm muốn đánh giá:", "Đánh giá",
                    JOptionPane.QUESTION_MESSAGE, null, names, names.length > 0 ? names[0] : null);
            // find the item with that name and open its product window
            for (OrderItem item : items) {
                if (item.getProductName().equals(choice)) {
                    Product p = productController.getProduct(item.getProductId());
                    // explain the rule if a review is not possible: "you can only review products of a
                    // delivered order, once per product" (the window still opens to read the reviews)
                    if (!productController.canReview(p)) {
                        UI.info(this, "Bạn chỉ đánh giá được sản phẩm của đơn đã giao, mỗi sản phẩm một lần.");
                    }
                    // ProductDialog needs the main window (JFrame) as its owner
                    new ProductDialog((JFrame) SwingUtilities.getWindowAncestor(this), p).setVisible(true);
                    return;
                }
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
