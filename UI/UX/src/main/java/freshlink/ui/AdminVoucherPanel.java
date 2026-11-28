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

/** Admin: discount codes, add a new one, turn on/off. */
public class AdminVoucherPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AdminController adminController = new AdminController();
    private final JTable table = UI.table("Mã", "Mô tả", "Loại", "Giảm", "Đơn tối thiểu", "Từ ngày", "Đến ngày",
            "Đã dùng", "Trạng thái");
    private ArrayList<Voucher> vouchers = new ArrayList<>();

    public AdminVoucherPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        UI.widths(table, 100, 330, 70, 80, 100, 90, 90, 70, 80);
        UI.alignRight(table, 3, 4);
        JButton add = UI.button("+ Thêm mã");
        JButton toggle = UI.plainButton("Bật / Tắt");
        add.addActionListener(e -> addVoucher());
        toggle.addActionListener(e -> toggle());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(toggle);
        buttons.add(add);
        add(UI.title("Mã giảm giá"), BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            vouchers = adminController.getVouchers();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (Voucher v : vouchers) {
            String value = v.getType().equals("PERCENT") ? v.getDiscountValue() + "%" : Format.money(v.getDiscountValue());
            String used = v.getUsedCount() + (v.getUsageLimit() == null ? "" : " / " + v.getUsageLimit());
            String state = !v.isActive() ? "Tắt" : (v.check(Long.MAX_VALUE) == null ? "Dùng được" : "Hết hạn/lượt");
            UI.model(table).addRow(new Object[] {v.getCode(), v.getDescription(),
                    v.getType().equals("PERCENT") ? "Phần trăm" : "Số tiền", value, Format.money(v.getMinOrderValue()),
                    Format.date(v.getStartDate().toLocalDate()), Format.date(v.getEndDate().toLocalDate()), used, state});
        }
    }

    private void toggle() {
        int row = table.getSelectedRow();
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

    private void addVoucher() {
        JTextField code = new JTextField(20);
        JTextField description = new JTextField(20);
        JComboBox<String> type = new JComboBox<>(new String[] {"Số tiền (đ)", "Phần trăm (%)"});
        JTextField value = new JTextField(20);
        JTextField minOrder = new JTextField("0", 20);
        JTextField maxDiscount = new JTextField(20);
        JTextField start = new JTextField(LocalDate.now().format(DAY), 20);
        JTextField end = new JTextField(LocalDate.now().plusMonths(1).format(DAY), 20);
        JTextField limit = new JTextField(20);
        String[] labels = {"Mã (vd. NOEL20K)", "Mô tả", "Loại", "Giá trị giảm", "Đơn tối thiểu (đ)",
                "Giảm tối đa (đ, để trống = không)", "Từ ngày (dd/MM/yyyy)", "Đến ngày (dd/MM/yyyy)",
                "Số lượt (để trống = không giới hạn)"};
        java.awt.Component[] fields = {code, description, type, value, minOrder, maxDiscount, start, end, limit};
        JPanel form = new JPanel(new GridBagLayout());
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i));
            form.add(fields[i], UI.gbc(1, i));
        }
        while (JOptionPane.showConfirmDialog(this, form, "Thêm mã giảm giá", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                long max = UI.number(maxDiscount.getText(), 0);
                long uses = UI.number(limit.getText(), 0);
                LocalDateTime from = LocalDate.parse(start.getText().trim(), DAY).atStartOfDay();
                LocalDateTime to = LocalDate.parse(end.getText().trim(), DAY).atTime(23, 59);
                adminController.addVoucher(code.getText(), description.getText(),
                        type.getSelectedIndex() == 0 ? "FIXED" : "PERCENT", UI.number(value.getText(), 0),
                        UI.number(minOrder.getText(), 0), max == 0 ? null : max, from, to,
                        uses == 0 ? null : (int) uses);
                refresh();
                return;
            } catch (DateTimeParseException e) {
                UI.error(this, new ShopException("Ngày phải có dạng dd/MM/yyyy, ví dụ 24/12/2026"));
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }
}
