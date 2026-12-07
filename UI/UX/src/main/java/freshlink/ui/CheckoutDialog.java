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

/**
 * Checkout: address, delivery day and time slot, payment method, note.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. Opened by CartPanel when the customer
 * presses the checkout button. It collects the choices and calls OrderController.checkout(...);
 * the Controller recalculates every amount and the Database tier saves the order in one transaction.
 * The summary shown here is only for information, the GUI never decides the price.
 *
 * Swing / OOP concepts shown:
 * - inheritance: the window IS a JDialog; "modal" (true) = the cart window waits until it is closed;
 * - GridBagLayout form (labels in column 0, inputs in column 1) with UI.gbc(x, y);
 * - radio buttons in a ButtonGroup (only one can be selected), created in a loop from the enum
 *   PaymentMethod.values(), so a new payment method in the enum appears here automatically;
 * - JComboBox of Address objects (it shows Address.toString()).
 */
public class CheckoutDialog extends JDialog {

    private final OrderController orderController = new OrderController();       // places the order
    private final AccountController accountController = new AccountController(); // reads the address book
    private final String voucherCode;                                            // voucher from the cart, or null
    private final JComboBox<Address> addressBox = new JComboBox<>();             // saved addresses
    private final JComboBox<String> dateBox = new JComboBox<>();                 // delivery days as text
    private final JComboBox<String> slotBox = new JComboBox<>(OrderController.DELIVERY_SLOTS); // time slots
    // one radio button per payment method (array as long as the enum)
    private final JRadioButton[] paymentButtons = new JRadioButton[PaymentMethod.values().length];
    private final JTextField noteField = new JTextField(30);                     // note for the shop
    // the real dates behind dateBox: item i of the combo box = dates.get(i)
    private final ArrayList<LocalDate> dates = OrderController.getDeliveryDates();
    private Order order;   // the placed order, or null if the dialog was cancelled

    /**
     * Builds the checkout window.
     *
     * @param owner       the main window (the dialog is centred on it)
     * @param items       the cart lines (for the summary)
     * @param voucherCode the voucher accepted in the cart, or null
     */
    public CheckoutDialog(JFrame owner, ArrayList<CartItem> items, String voucherCode) {
        // title "Đặt hàng" (Place order); true = modal
        super(owner, "Đặt hàng", true);
        this.voucherCode = voucherCode;

        // ---- the form, title "Thông tin giao hàng" (Delivery information) in row 0 ----
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        form.add(UI.title("Thông tin giao hàng"), UI.gbc(0, 0));

        // ---- row 1: "Giao đến" (Deliver to): address combo box + button "+ Địa chỉ mới" (new address) ----
        form.add(new JLabel("Giao đến:"), UI.gbc(0, 1));
        JPanel addressRow = new JPanel(new BorderLayout(5, 0));
        JButton newAddress = UI.plainButton("+ Địa chỉ mới");
        // reuse the "add address" dialog of AccountPanel; if an address was saved, reload the list
        newAddress.addActionListener(e -> {
            if (AccountPanel.showAddAddressDialog(this)) {
                loadAddresses();
            }
        });
        addressBox.setPreferredSize(new java.awt.Dimension(520, 30));
        addressRow.add(addressBox, BorderLayout.CENTER);
        addressRow.add(newAddress, BorderLayout.EAST);
        form.add(addressRow, UI.gbc(1, 1));

        // ---- rows 2-3: delivery day ("Ngày giao") and time slot ("Khung giờ") ----
        // each date becomes a text such as "08/12/2026 (hôm nay)" = today or "(ngày mai)" = tomorrow
        for (LocalDate d : dates) {
            String text = Format.date(d);
            if (d.equals(LocalDate.now())) {
                text += " (hôm nay)";
            } else if (d.equals(LocalDate.now().plusDays(1))) {
                text += " (ngày mai)";
            }
            dateBox.addItem(text);
        }
        // tomorrow is selected by default
        dateBox.setSelectedIndex(1);
        form.add(new JLabel("Ngày giao:"), UI.gbc(0, 2));
        form.add(dateBox, UI.gbc(1, 2));
        form.add(new JLabel("Khung giờ:"), UI.gbc(0, 3));
        form.add(slotBox, UI.gbc(1, 3));

        // payment: one radio button for each value of the enum PaymentMethod
        // GridLayout(0, 2) = two columns, as many rows as needed
        JPanel payments = new JPanel(new GridLayout(0, 2));
        ButtonGroup group = new ButtonGroup();
        PaymentMethod[] methods = PaymentMethod.values();
        for (int i = 0; i < methods.length; i++) {
            paymentButtons[i] = new JRadioButton(methods[i].getLabel());
            group.add(paymentButtons[i]);
            payments.add(paymentButtons[i]);
        }
        // the first method (COD, cash on delivery) is selected by default
        paymentButtons[0].setSelected(true);
        // row 4: label "Thanh toán" (Payment) kept at the top-left of its cell
        GridBagConstraints g = UI.gbc(0, 4);
        g.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Thanh toán:"), g);
        form.add(payments, UI.gbc(1, 4));
        // row 5: "Ghi chú" (Note)
        form.add(new JLabel("Ghi chú:"), UI.gbc(0, 5));
        form.add(noteField, UI.gbc(1, 5));

        // ---- row 6: summary "N sản phẩm, tạm tính ..., mã giảm giá ..., phí giao hàng ..." ----
        // (N products, subtotal, voucher code, shipping fee) - for information only
        long subtotal = CartController.getSubtotal(items);
        String summary = "<html>" + items.size() + " sản phẩm, tạm tính <b>" + Format.money(subtotal) + "</b>"
                + (voucherCode == null ? "" : ", mã giảm giá <b>" + voucherCode + "</b>")
                + "<br>Phí giao hàng: " + Format.money(CartController.getShippingFee(subtotal)) + "</html>";
        form.add(new JLabel(summary), UI.gbc(1, 6));

        // ---- buttons: "Xác nhận đặt hàng" (confirm order) and "Quay lại giỏ" (back to the cart) ----
        JButton confirm = UI.button("Xác nhận đặt hàng");
        JButton cancel = UI.plainButton("Quay lại giỏ");
        confirm.addActionListener(e -> placeOrder());
        cancel.addActionListener(e -> dispose());   // dispose() closes the dialog
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(confirm);

        // a JDialog uses BorderLayout by default: form in the centre, buttons at the bottom
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        loadAddresses();
        pack();                        // size the window to fit its content
        setLocationRelativeTo(owner);  // centre it on the main window
    }

    /** Fills the address combo box from the customer's address book (default address first). */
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

    /** The confirm button: sends the choices to the Controller and shows the result. */
    private void placeOrder() {
        // find which radio button is selected; its index is the index in PaymentMethod.values()
        PaymentMethod payment = null;
        for (int i = 0; i < paymentButtons.length; i++) {
            if (paymentButtons[i].isSelected()) {
                payment = PaymentMethod.values()[i];
            }
        }
        try {
            // the Controller checks everything, recalculates the money and saves the order
            order = orderController.checkout((Address) addressBox.getSelectedItem(),
                    dates.get(dateBox.getSelectedIndex()), (String) slotBox.getSelectedItem(), payment,
                    voucherCode, noteField.getText());
            // success message: "Order placed! Order code / Total / Delivery on ..."
            UI.info(this, "Đặt hàng thành công!\nMã đơn: " + order.getOrderCode()
                    + "\nTổng tiền: " + Format.money(order.getTotal())
                    + "\nGiao ngày " + Format.date(order.getDeliveryDate()) + ", " + order.getDeliverySlot());
            dispose();
        } catch (ShopException e) {
            // e.g. no address, not enough stock, voucher used up: show the reason, keep the dialog open
            UI.error(this, e);
        }
    }

    /**
     * Read by CartPanel after the dialog is closed.
     *
     * @return the placed order, or null if the customer went back without ordering
     */
    public Order getOrder() {
        return order;
    }
}
