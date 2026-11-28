package freshlink.ui;

import freshlink.controller.AdminController;
import freshlink.controller.ShopException;
import freshlink.database.model.User;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;

/** Admin: search accounts, lock and unlock them. */
public class AdminUserPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();
    private final JTextField searchField = new JTextField(20);
    private final JTable table = UI.table("ID", "Tên đăng nhập", "Họ và tên", "Điện thoại", "Email", "Vai trò",
            "Trạng thái");
    private ArrayList<User> users = new ArrayList<>();

    public AdminUserPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Người dùng"));
        top.add(new JLabel("    Tìm:"));
        top.add(searchField);
        JButton search = UI.plainButton("Tìm");
        search.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        top.add(search);
        UI.widths(table, 40, 120, 180, 110, 200, 140, 90);
        JButton toggle = UI.button("Khóa / Mở khóa");
        toggle.addActionListener(e -> toggle());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(toggle);
        add(top, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            users = adminController.getUsers(searchField.getText());
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (User u : users) {
            UI.model(table).addRow(new Object[] {u.getUserId(), u.getUsername(), u.getFullName(), u.getPhone(),
                    u.getEmail() == null ? "" : u.getEmail(), u.getRoleName(), u.isActive() ? "Hoạt động" : "Đã khóa"});
        }
    }

    private void toggle() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một người dùng");
            return;
        }
        User u = users.get(row);
        String action = u.isActive() ? "Khóa" : "Mở khóa";
        if (!UI.confirm(this, action + " tài khoản " + u.getUsername() + "?")) {
            return;
        }
        try {
            adminController.toggleUser(u);
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
