package freshlink.ui;

import freshlink.controller.AccountController;
import freshlink.controller.CartController;
import freshlink.controller.Format;
import freshlink.controller.OrderController;
import freshlink.controller.ShopException;
import freshlink.database.model.Address;
import freshlink.database.model.CartItem;
import freshlink.database.model.Order;
import freshlink.database.model.PaymentMethod;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;

/** Checkout: address, delivery day and time slot, payment method, note. */
public class CheckoutDialog extends JDialog {

    private final OrderController orderController = new OrderController();
    private final AccountController accountController = new AccountController();
    private final String voucherCode;
    private final JComboBox<Address> addressBox = new JComboBox<>();
    private final JComboBox<String> dateBox = new JComboBox<>();
    private final JComboBox<String> slotBox = new JComboBox<>(OrderController.DELIVERY_SLOTS);
    private final JRadioButton[] paymentButtons = new JRadioButton[PaymentMethod.values().length];
    private final JTextField noteField = new JTextField(30);
    private final ArrayList<LocalDate> dates = OrderController.getDeliveryDates();
    private Order order;   // the placed order, or null if the dialog was cancelled

    public CheckoutDialog(JFrame owner, ArrayList<CartItem> items, String voucherCode) {
        super(owner, "Đặt hàng", true);
        this.voucherCode = voucherCode;

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        form.add(UI.title("Thông tin giao hàng"), UI.gbc(0, 0));

        form.add(new JLabel("Giao đến:"), UI.gbc(0, 1));
        JPanel addressRow = new JPanel(new BorderLayout(5, 0));
        JButton newAddress = UI.plainButton("+ Địa chỉ mới");
        newAddress.addActionListener(e -> {
            if (AccountPanel.showAddAddressDialog(this)) {
                loadAddresses();
            }
        });
        addressBox.setPreferredSize(new java.awt.Dimension(520, 30));
        addressRow.add(addressBox, BorderLayout.CENTER);
        addressRow.add(newAddress, BorderLayout.EAST);
        form.add(addressRow, UI.gbc(1, 1));

        for (LocalDate d : dates) {
            String text = Format.date(d);
            if (d.equals(LocalDate.now())) {
                text += " (hôm nay)";
            } else if (d.equals(LocalDate.now().plusDays(1))) {
                text += " (ngày mai)";
            }
            dateBox.addItem(text);
        }
        dateBox.setSelectedIndex(1);
        form.add(new JLabel("Ngày giao:"), UI.gbc(0, 2));
        form.add(dateBox, UI.gbc(1, 2));
        form.add(new JLabel("Khung giờ:"), UI.gbc(0, 3));
        form.add(slotBox, UI.gbc(1, 3));

        // payment: one radio button for each value of the enum PaymentMethod
        JPanel payments = new JPanel(new GridLayout(0, 2));
        ButtonGroup group = new ButtonGroup();
        PaymentMethod[] methods = PaymentMethod.values();
        for (int i = 0; i < methods.length; i++) {
            paymentButtons[i] = new JRadioButton(methods[i].getLabel());
            group.add(paymentButtons[i]);
            payments.add(paymentButtons[i]);
        }
        paymentButtons[0].setSelected(true);
        GridBagConstraints g = UI.gbc(0, 4);
        g.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Thanh toán:"), g);
        form.add(payments, UI.gbc(1, 4));
        form.add(new JLabel("Ghi chú:"), UI.gbc(0, 5));
        form.add(noteField, UI.gbc(1, 5));

        long subtotal = CartController.getSubtotal(items);
        String summary = "<html>" + items.size() + " sản phẩm, tạm tính <b>" + Format.money(subtotal) + "</b>"
                + (voucherCode == null ? "" : ", mã giảm giá <b>" + voucherCode + "</b>")
                + "<br>Phí giao hàng: " + Format.money(CartController.getShippingFee(subtotal)) + "</html>";
        form.add(new JLabel(summary), UI.gbc(1, 6));

        JButton confirm = UI.button("Xác nhận đặt hàng");
        JButton cancel = UI.plainButton("Quay lại giỏ");
        confirm.addActionListener(e -> placeOrder());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(confirm);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        loadAddresses();
        pack();
        setLocationRelativeTo(owner);
    }

    private void loadAddresses() {
        try {
            addressBox.removeAllItems();
            for (Address a : accountController.getAddresses()) {
                addressBox.addItem(a);
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void placeOrder() {
        PaymentMethod payment = null;
        for (int i = 0; i < paymentButtons.length; i++) {
            if (paymentButtons[i].isSelected()) {
                payment = PaymentMethod.values()[i];
            }
        }
        try {
            order = orderController.checkout((Address) addressBox.getSelectedItem(),
                    dates.get(dateBox.getSelectedIndex()), (String) slotBox.getSelectedItem(), payment,
                    voucherCode, noteField.getText());
            UI.info(this, "Đặt hàng thành công!\nMã đơn: " + order.getOrderCode()
                    + "\nTổng tiền: " + Format.money(order.getTotal())
                    + "\nGiao ngày " + Format.date(order.getDeliveryDate()) + ", " + order.getDeliverySlot());
            dispose();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    public Order getOrder() {
        return order;
    }
}
