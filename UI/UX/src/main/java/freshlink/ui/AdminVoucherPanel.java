package freshlink.ui;

import freshlink.controller.AdminController;
import freshlink.controller.Format;
import freshlink.controller.ShopException;
import freshlink.database.model.Voucher;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

/**
 * Admin: discount codes, add a new one, turn on/off.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. This is the tab "Mã giảm giá"
 * ("Discount codes") of the admin main window. It only calls AdminController (Controller tier);
 * the validation of a new voucher (code format, value, dates, duplicate code) happens there.
 *
 * Swing / Java concepts shown:
 * - extends JPanel and implements the interface Refreshable;
 * - a form built with GridBagLayout and shown inside JOptionPane.showConfirmDialog (a modal dialog);
 * - a while loop that re-opens the form until the input is valid or the admin presses Cancel;
 * - catching two kinds of exceptions: DateTimeParseException (bad date text) and ShopException.
 */
public class AdminVoucherPanel extends JPanel implements Refreshable {

    /** Date format typed by the admin, e.g. 24/12/2026. */
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AdminController adminController = new AdminController();   // Controller tier
    // table columns: code, description, type, discount, minimum order, from, to, used, status
    private final JTable table = UI.table("Mã", "Mô tả", "Loại", "Giảm", "Đơn tối thiểu", "Từ ngày", "Đến ngày",
            "Đã dùng", "Trạng thái");
    // the Voucher objects of the table: row i = vouchers.get(i)
    private ArrayList<Voucher> vouchers = new ArrayList<>();

    /** Builds the screen: title on top, voucher table in the middle, buttons at the bottom. */
    public AdminVoucherPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // column widths, and the money columns (discount, minimum order) aligned right
        UI.widths(table, 100, 330, 70, 80, 100, 90, 90, 70, 80);
        UI.alignRight(table, 3, 4);
        // buttons "+ Thêm mã" (add code) and "Bật / Tắt" (on / off), each with a lambda listener
        JButton add = UI.button("+ Thêm mã");
        JButton toggle = UI.plainButton("Bật / Tắt");
        add.addActionListener(e -> addVoucher());
        toggle.addActionListener(e -> toggle());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(toggle);
        buttons.add(add);
        // place title, table and buttons in the BorderLayout
        add(UI.title("Mã giảm giá"), BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: reloads all vouchers into the table. */
    @Override
    public void refresh() {
        // ask the Controller for the vouchers; on error show the message and stop
        try {
            vouchers = adminController.getVouchers();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // rebuild the table rows
        UI.model(table).setRowCount(0);
        for (Voucher v : vouchers) {
            // discount column: "10%" for a percent voucher, "50.000đ" for a fixed one
            String value = v.getType().equals("PERCENT") ? v.getDiscountValue() + "%" : Format.money(v.getDiscountValue());
            // used column: "3 / 100", or just "3" when there is no limit
            String used = v.getUsedCount() + (v.getUsageLimit() == null ? "" : " / " + v.getUsageLimit());
            // status: "Tắt" (off); otherwise check(...) with a huge amount so only the dates and the
            // usage limit matter -> "Dùng được" (usable) or "Hết hạn/lượt" (expired / used up)
            String state = !v.isActive() ? "Tắt" : (v.check(Long.MAX_VALUE) == null ? "Dùng được" : "Hết hạn/lượt");
            // type column: "Phần trăm" (percent) or "Số tiền" (amount)
            UI.model(table).addRow(new Object[] {v.getCode(), v.getDescription(),
                    v.getType().equals("PERCENT") ? "Phần trăm" : "Số tiền", value, Format.money(v.getMinOrderValue()),
                    Format.date(v.getStartDate().toLocalDate()), Format.date(v.getEndDate().toLocalDate()), used, state});
        }
    }

    /** Turns the selected voucher on or off. */
    private void toggle() {
        int row = table.getSelectedRow();
        // nothing selected -> "please select a code"
        if (row < 0) {
            UI.info(this, "Hãy chọn một mã");
            return;
        }
        try {
            adminController.toggleVoucher(vouchers.get(row));
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** Opens the "add voucher" form and saves the new voucher through the Controller. */
    private void addVoucher() {
        // ---- the input fields; start = today, end = in one month, minimum order = 0 by default ----
        JTextField code = new JTextField(20);
        JTextField description = new JTextField(20);
        // "Số tiền (đ)" = fixed amount, "Phần trăm (%)" = percent
        JComboBox<String> type = new JComboBox<>(new String[] {"Số tiền (đ)", "Phần trăm (%)"});
        JTextField value = new JTextField(20);
        JTextField minOrder = new JTextField("0", 20);
        JTextField maxDiscount = new JTextField(20);
        JTextField start = new JTextField(LocalDate.now().format(DAY), 20);
        JTextField end = new JTextField(LocalDate.now().plusMonths(1).format(DAY), 20);
        JTextField limit = new JTextField(20);
        // labels: code (e.g. NOEL20K), description, type, discount value, minimum order,
        // maximum discount (empty = none), from date, to date, number of uses (empty = unlimited)
        String[] labels = {"Mã (vd. NOEL20K)", "Mô tả", "Loại", "Giá trị giảm", "Đơn tối thiểu (đ)",
                "Giảm tối đa (đ, để trống = không)", "Từ ngày (dd/MM/yyyy)", "Đến ngày (dd/MM/yyyy)",
                "Số lượt (để trống = không giới hạn)"};
        // the fields in the same order as the labels (Component = common superclass of all of them)
        java.awt.Component[] fields = {code, description, type, value, minOrder, maxDiscount, start, end, limit};
        // two columns with GridBagLayout: label in column 0, field in column 1, one row per pair
        JPanel form = new JPanel(new GridBagLayout());
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i));
            form.add(fields[i], UI.gbc(1, i));
        }
        // show the form in an OK / Cancel dialog ("Thêm mã giảm giá" = add discount code);
        // the loop runs again after an error, so the admin can correct the input
        while (JOptionPane.showConfirmDialog(this, form, "Thêm mã giảm giá", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                // empty "max" and "uses" boxes give 0, which is turned into null (no limit) below
                long max = UI.number(maxDiscount.getText(), 0);
                long uses = UI.number(limit.getText(), 0);
                // the start day begins at 00:00, the end day lasts until 23:59
                LocalDateTime from = LocalDate.parse(start.getText().trim(), DAY).atStartOfDay();
                LocalDateTime to = LocalDate.parse(end.getText().trim(), DAY).atTime(23, 59);
                // combo index 0 = FIXED, 1 = PERCENT; the Controller validates everything
                adminController.addVoucher(code.getText(), description.getText(),
                        type.getSelectedIndex() == 0 ? "FIXED" : "PERCENT", UI.number(value.getText(), 0),
                        UI.number(minOrder.getText(), 0), max == 0 ? null : max, from, to,
                        uses == 0 ? null : (int) uses);
                // saved: reload the table and leave the loop
                refresh();
                return;
            } catch (DateTimeParseException e) {
                // the date text is not dd/MM/yyyy -> "the date must look like dd/MM/yyyy, e.g. 24/12/2026"
                UI.error(this, new ShopException("Ngày phải có dạng dd/MM/yyyy, ví dụ 24/12/2026"));
            } catch (ShopException e) {
                // a rule of the Controller was broken (message from AdminController)
                UI.error(this, e);
            }
        }
    }
}
