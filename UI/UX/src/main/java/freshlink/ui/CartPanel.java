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

/** The cart: change quantities, try a voucher, see the totals, go to checkout. */
public class CartPanel extends JPanel implements Refreshable {

    private final CartController cartController = new CartController();
    private final MainFrame frame;
    private final JTable table = UI.table("Sản phẩm", "Đơn vị", "Đơn giá", "Số lượng", "Thành tiền");
    private final JTextField voucherField = new JTextField(12);
    private final JLabel voucherInfo = new JLabel(" ");
    private final JLabel subtotalLabel = new JLabel();
    private final JLabel discountLabel = new JLabel();
    private final JLabel shippingLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();
    private ArrayList<CartItem> items = new ArrayList<>();
    private Voucher voucher;   // the voucher that was applied, or null

    public CartPanel(MainFrame frame) {
        super(new BorderLayout(10, 10));
        this.frame = frame;
        setBorder(UI.padding(10));
        UI.widths(table, 300, 120, 110, 90, 120);
        UI.alignRight(table, 2, 3);
        UI.highlight(table, 4);

        JPanel lineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton minus = UI.plainButton("  −  ");
        JButton plus = UI.plainButton("  +  ");
        JButton remove = UI.plainButton("Xóa khỏi giỏ");
        minus.addActionListener(e -> changeQuantity(-1));
        plus.addActionListener(e -> changeQuantity(+1));
        remove.addActionListener(e -> changeQuantity(0));
        lineButtons.add(new JLabel("Dòng đã chọn:"));
        lineButtons.add(minus);
        lineButtons.add(plus);
        lineButtons.add(remove);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(UI.title("Giỏ hàng của bạn"), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        left.add(lineButtons, BorderLayout.SOUTH);

        // right: summary
        JPanel summary = UI.card(new JPanel(new GridBagLayout()));
        summary.add(UI.bold("Mã giảm giá"), UI.gbc(0, 0));
        JPanel voucherRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        voucherRow.setOpaque(false);
        JButton apply = UI.plainButton("Áp dụng");
        apply.addActionListener(e -> applyVoucher());
        voucherRow.add(voucherField);
        voucherRow.add(apply);
        java.awt.GridBagConstraints g = UI.gbc(0, 1);
        g.gridwidth = 2;
        summary.add(voucherRow, g);
        g = UI.gbc(0, 2);
        g.gridwidth = 2;
        summary.add(voucherInfo, g);
        String[] names = {"Tạm tính", "Giảm giá", "Phí giao hàng", "Tổng cộng"};
        JLabel[] values = {subtotalLabel, discountLabel, shippingLabel, totalLabel};
        for (int i = 0; i < names.length; i++) {
            summary.add(new JLabel(names[i]), UI.gbc(0, i + 3));
            values[i].setHorizontalAlignment(JLabel.RIGHT);
            summary.add(values[i], UI.gbc(1, i + 3));
        }
        totalLabel.setFont(UI.font(java.awt.Font.BOLD, 20));
        totalLabel.setForeground(UI.ORANGE);
        JLabel freeShip = new JLabel("<html><font color='#6B7280'>Miễn phí giao hàng cho đơn từ "
                + Format.money(CartController.FREE_SHIPPING_FROM) + "</font></html>");
        g = UI.gbc(0, 7);
        g.gridwidth = 2;
        summary.add(freeShip, g);
        JButton order = UI.button("ĐẶT HÀNG");
        order.setPreferredSize(new Dimension(280, 42));
        order.addActionListener(e -> checkout());
        g = UI.gbc(0, 8);
        g.gridwidth = 2;
        summary.add(order, g);

        JPanel right = new JPanel(new BorderLayout());
        right.add(summary, BorderLayout.NORTH);
        add(left, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
    }

    @Override
    public void refresh() {
        try {
            items = cartController.getItems();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (CartItem i : items) {
            UI.model(table).addRow(new Object[] {i.getProductName(), i.getUnit(), Format.money(i.getPrice()),
                    i.getQuantity(), Format.money(i.getLineTotal())});
        }
        updateTotals();
    }

    private void updateTotals() {
        long subtotal = CartController.getSubtotal(items);
        long discount = 0;
        if (voucher != null) {
            discount = voucher.getDiscount(CartController.getVoucherBase(items));
            if (discount == 0) {
                voucherInfo.setText("<html><font color='#D32F2F'>" + voucher.check(CartController.getVoucherBase(items))
                        + "</font></html>");
            }
        }
        long shipping = items.isEmpty() ? 0 : CartController.getShippingFee(subtotal);
        subtotalLabel.setText(Format.money(subtotal));
        discountLabel.setText("-" + Format.money(discount));
        shippingLabel.setText(Format.money(shipping));
        totalLabel.setText(Format.money(subtotal - discount + shipping));
    }

    private void applyVoucher() {
        try {
            voucher = cartController.checkVoucher(voucherField.getText(), items);
            voucherInfo.setText("<html><font color='#0A8F3C'>Đã áp dụng: " + voucher.getDescription() + "</font></html>");
        } catch (ShopException e) {
            voucher = null;
            voucherInfo.setText("<html><font color='#D32F2F'>" + e.getMessage() + "</font></html>");
        }
        updateTotals();
    }

    /** change -1 / +1 changes the quantity, 0 removes the line. */
    private void changeQuantity(int change) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một dòng trong giỏ hàng");
            return;
        }
        CartItem item = items.get(row);
        try {
            cartController.setQuantity(item, change == 0 ? 0 : item.getQuantity() + change);
            refresh();
            if (row < table.getRowCount()) {
                table.setRowSelectionInterval(row, row);
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void checkout() {
        if (items.isEmpty()) {
            UI.info(this, "Giỏ hàng đang trống. Hãy chọn sản phẩm ở tab Cửa hàng.");
            return;
        }
        String code = (voucher == null) ? null : voucher.getCode();
        CheckoutDialog dialog = new CheckoutDialog(frame, items, code);
        dialog.setVisible(true);
        if (dialog.getOrder() != null) {
            voucher = null;
            voucherField.setText("");
            voucherInfo.setText(" ");
            frame.showTab("Đơn hàng của tôi");
        } else {
            refresh();
        }
    }
}
