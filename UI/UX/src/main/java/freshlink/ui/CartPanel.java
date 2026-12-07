package freshlink.ui;

import freshlink.controller.CartController;
import freshlink.controller.Format;
import freshlink.controller.ShopException;
import freshlink.database.model.CartItem;
import freshlink.database.model.Voucher;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;

/**
 * The cart: change quantities, try a voucher, see the totals, go to checkout.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. The tab "Giỏ hàng" ("Cart") of the
 * customer's main window. It calls CartController (cart lines, stock check, voucher check, money
 * rules); the order itself is placed by CheckoutDialog through OrderController.
 * The totals shown here are a preview: OrderController calculates them again at checkout.
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - BorderLayout (cart table in the centre, summary card on the right) and GridBagLayout (summary);
 * - static methods of CartController (getSubtotal, getShippingFee ...) called without an object;
 * - polymorphism: voucher.getDiscount(...) works the same for a PercentVoucher and a FixedVoucher;
 * - a reference to the main window (MainFrame) so this panel can switch tabs after an order.
 */
public class CartPanel extends JPanel implements Refreshable {

    private final CartController cartController = new CartController();   // Controller tier
    private final MainFrame frame;                                         // main window (to change tab)
    // cart table; columns: product, unit, unit price, quantity, line total
    private final JTable table = UI.table("Sản phẩm", "Đơn vị", "Đơn giá", "Số lượng", "Thành tiền");
    private final JTextField voucherField = new JTextField(12);   // voucher code typed by the customer
    private final JLabel voucherInfo = new JLabel(" ");          // green "applied" or red error text
    // the four money lines of the summary
    private final JLabel subtotalLabel = new JLabel();
    private final JLabel discountLabel = new JLabel();
    private final JLabel shippingLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();
    // the cart lines shown in the table: row i = items.get(i)
    private ArrayList<CartItem> items = new ArrayList<>();
    private Voucher voucher;   // the voucher that was applied, or null

    /**
     * Builds the cart screen.
     *
     * @param frame the main window that contains this tab
     */
    public CartPanel(MainFrame frame) {
        super(new BorderLayout(10, 10));
        this.frame = frame;
        setBorder(UI.padding(10));
        // column widths; prices right-aligned; line total (column 4) in bold orange
        UI.widths(table, 300, 120, 110, 90, 120);
        UI.alignRight(table, 2, 3);
        UI.highlight(table, 4);

        // ---- buttons under the table for the selected line: −, +, "Xóa khỏi giỏ" (remove from cart) ----
        JPanel lineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton minus = UI.plainButton("  −  ");
        JButton plus = UI.plainButton("  +  ");
        JButton remove = UI.plainButton("Xóa khỏi giỏ");
        // one method for the three buttons: -1, +1, or 0 = remove the line
        minus.addActionListener(e -> changeQuantity(-1));
        plus.addActionListener(e -> changeQuantity(+1));
        remove.addActionListener(e -> changeQuantity(0));
        lineButtons.add(new JLabel("Dòng đã chọn:"));   // "selected line:"
        lineButtons.add(minus);
        lineButtons.add(plus);
        lineButtons.add(remove);

        // ---- left part: title "Giỏ hàng của bạn" (Your cart), table, line buttons ----
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Giỏ hàng của bạn"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        left.add(lineButtons, BorderLayout.SOUTH);

        // right: summary
        // a white card with GridBagLayout; row 0: "Mã giảm giá" (Discount code)
        JPanel summary = UI.card(new JPanel(new GridBagLayout()));
        summary.add(UI.bold("Mã giảm giá"), UI.gbc(0, 0));
        // row 1: voucher box + "Áp dụng" (Apply) button, spanning both columns (gridwidth = 2)
        JPanel voucherRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        voucherRow.setOpaque(false);   // transparent, so the white card shows through
        JButton apply = UI.plainButton("Áp dụng");
        apply.addActionListener(e -> applyVoucher());
        voucherRow.add(voucherField);
        voucherRow.add(apply);
        java.awt.GridBagConstraints g = UI.gbc(0, 1);
        g.gridwidth = 2;
        summary.add(voucherRow, g);
        // row 2: voucher message
        g = UI.gbc(0, 2);
        g.gridwidth = 2;
        summary.add(voucherInfo, g);
        // rows 3-6: subtotal, discount, shipping fee, total (name on the left, amount on the right)
        String[] names = {"Tạm tính", "Giảm giá", "Phí giao hàng", "Tổng cộng"};
        JLabel[] values = {subtotalLabel, discountLabel, shippingLabel, totalLabel};
        for (int i = 0; i < names.length; i++) {
            summary.add(new JLabel(names[i]), UI.gbc(0, i + 3));
            values[i].setHorizontalAlignment(JLabel.RIGHT);
            summary.add(values[i], UI.gbc(1, i + 3));
        }
        // the total is big, bold and orange
        totalLabel.setFont(UI.font(java.awt.Font.BOLD, 20));
        totalLabel.setForeground(UI.ORANGE);
        // row 7: grey hint "free delivery for orders from 300.000đ"
        JLabel freeShip = new JLabel("<html><font color='#6B7280'>Miễn phí giao hàng cho đơn từ "
                + Format.money(CartController.FREE_SHIPPING_FROM) + "</font></html>");
        g = UI.gbc(0, 7);
        g.gridwidth = 2;
        summary.add(freeShip, g);
        // row 8: big button "ĐẶT HÀNG" (PLACE ORDER) -> opens the checkout dialog
        JButton order = UI.button("ĐẶT HÀNG");
        order.setPreferredSize(new Dimension(280, 42));
        order.addActionListener(e -> checkout());
        g = UI.gbc(0, 8);
        g.gridwidth = 2;
        summary.add(order, g);

        // the card is put at the top (NORTH) of the right panel so it does not stretch in height
        JPanel right = new JPanel(new BorderLayout());
        right.add(summary, BorderLayout.NORTH);
        add(left, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
    }

    /** From Refreshable: reloads the cart lines from the database and updates the totals. */
    @Override
    public void refresh() {
        // ask the Controller for the cart (current prices and stock)
        try {
            items = cartController.getItems();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // rebuild the table rows
        UI.model(table).setRowCount(0);
        for (CartItem i : items) {
            UI.model(table).addRow(new Object[] {i.getProductName(), i.getUnit(), Format.money(i.getPrice()),
                    i.getQuantity(), Format.money(i.getLineTotal())});
        }
        updateTotals();
    }

    /** Calculates and shows subtotal, discount, shipping fee and total with the rules of CartController. */
    private void updateTotals() {
        long subtotal = CartController.getSubtotal(items);
        long discount = 0;
        // with a voucher: the discount is calculated only on the voucher-eligible products
        if (voucher != null) {
            discount = voucher.getDiscount(CartController.getVoucherBase(items));
            // 0 = the voucher no longer applies (e.g. the cart became too small): show the reason in red
            if (discount == 0) {
                voucherInfo.setText("<html><font color='#D32F2F'>" + voucher.check(CartController.getVoucherBase(items))
                        + "</font></html>");
            }
        }
        // no shipping fee for an empty cart
        long shipping = items.isEmpty() ? 0 : CartController.getShippingFee(subtotal);
        subtotalLabel.setText(Format.money(subtotal));
        discountLabel.setText("-" + Format.money(discount));
        shippingLabel.setText(Format.money(shipping));
        // total = subtotal - discount + shipping
        totalLabel.setText(Format.money(subtotal - discount + shipping));
    }

    /** "Áp dụng": asks the Controller to check the typed code against the cart. */
    private void applyVoucher() {
        try {
            voucher = cartController.checkVoucher(voucherField.getText(), items);
            // green text "Đã áp dụng: ..." = "applied: <description>"
            voucherInfo.setText("<html><font color='#0A8F3C'>Đã áp dụng: " + voucher.getDescription() + "</font></html>");
        } catch (ShopException e) {
            // invalid / expired / used up / order too small: forget the voucher and show the reason in red
            voucher = null;
            voucherInfo.setText("<html><font color='#D32F2F'>" + e.getMessage() + "</font></html>");
        }
        updateTotals();
    }

    /**
     * Changes the quantity of the selected line.
     *
     * @param change -1 / +1 changes the quantity, 0 removes the line
     */
    private void changeQuantity(int change) {
        int row = table.getSelectedRow();
        // nothing selected -> "please select a line in the cart"
        if (row < 0) {
            UI.info(this, "Hãy chọn một dòng trong giỏ hàng");
            return;
        }
        CartItem item = items.get(row);
        try {
            // new quantity: 0 (remove) or old quantity +/- 1; the Controller checks the stock
            // (and a quantity of 0 after "−" also removes the line)
            cartController.setQuantity(item, change == 0 ? 0 : item.getQuantity() + change);
            refresh();
            // keep the same row selected, so the user can press + or − again
            if (row < table.getRowCount()) {
                table.setRowSelectionInterval(row, row);
            }
        } catch (ShopException e) {
            // e.g. "only N left"
            UI.error(this, e);
        }
    }

    /** "ĐẶT HÀNG": opens the modal checkout dialog and reacts to its result. */
    private void checkout() {
        if (items.isEmpty()) {
            // "the cart is empty. Choose products in the Shop tab."
            UI.info(this, "Giỏ hàng đang trống. Hãy chọn sản phẩm ở tab Cửa hàng.");
            return;
        }
        // pass the applied voucher code (or null) to the dialog
        String code = (voucher == null) ? null : voucher.getCode();
        CheckoutDialog dialog = new CheckoutDialog(frame, items, code);
        // modal: this line waits until the dialog is closed
        dialog.setVisible(true);
        if (dialog.getOrder() != null) {
            // ordered: forget the voucher and go to the tab "Đơn hàng của tôi" (My orders)
            voucher = null;
            voucherField.setText("");
            voucherInfo.setText(" ");
            frame.showTab("Đơn hàng của tôi");
        } else {
            // not ordered: reload the cart (stock or prices may have changed)
            refresh();
        }
    }
}
