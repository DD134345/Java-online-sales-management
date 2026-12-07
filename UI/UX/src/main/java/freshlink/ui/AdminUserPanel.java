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

/**
 * Admin: search accounts, lock and unlock them.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. This is the tab "Người dùng" ("Users")
 * of the admin main window. It only talks to AdminController (Controller tier), which checks
 * the admin role and calls UserDAO.
 *
 * Swing / OOP concepts shown:
 * - inheritance: the screen IS a JPanel (extends JPanel);
 * - interface Refreshable: MainFrame calls refresh() each time the tab is opened (polymorphism);
 * - BorderLayout (top bar / table / buttons) and FlowLayout (rows of components);
 * - event listeners written as lambdas: e -> refresh();
 * - a JTable whose rows are filled from a list of User objects.
 */
public class AdminUserPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();   // Controller tier
    private final JTextField searchField = new JTextField(20);              // search box (20 columns wide)
    // the table of accounts; columns: ID, username, full name, phone, e-mail, role, status
    private final JTable table = UI.table("ID", "Tên đăng nhập", "Họ và tên", "Điện thoại", "Email", "Vai trò",
            "Trạng thái");
    // the User objects shown in the table: row i of the table = users.get(i)
    private ArrayList<User> users = new ArrayList<>();

    /** Builds the screen: search bar on top, table in the middle, lock button at the bottom. */
    public AdminUserPanel() {
        // BorderLayout with 6 px vertical gap between the regions
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // ---- top bar: title "Người dùng" (Users), "Tìm:" (Search) label, search box and button ----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Người dùng"));
        top.add(new JLabel("    Tìm:"));
        top.add(searchField);
        JButton search = UI.plainButton("Tìm");
        // clicking "Tìm" or pressing Enter in the search box reloads the table with the keyword
        search.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        top.add(search);
        // preferred column widths in pixels
        UI.widths(table, 40, 120, 180, 110, 200, 140, 90);
        // ---- bottom: button "Khóa / Mở khóa" (Lock / Unlock) ----
        JButton toggle = UI.button("Khóa / Mở khóa");
        toggle.addActionListener(e -> toggle());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(toggle);
        // place the three parts in the BorderLayout
        add(top, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);   // table inside a scroll pane
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: loads the users (all, or matching the search text) into the table. */
    @Override
    public void refresh() {
        // ask the Controller; an empty search box means "all users"
        try {
            users = adminController.getUsers(searchField.getText());
        } catch (ShopException e) {
            // the Controller's message is shown in a dialog, the table stays as it is
            UI.error(this, e);
            return;
        }
        // empty the table, then add one row per user
        UI.model(table).setRowCount(0);
        for (User u : users) {
            // getRoleName() is polymorphic: "Khách hàng" / "Quản trị viên" / ... depending on the subclass;
            // "Hoạt động" = active, "Đã khóa" = locked
            UI.model(table).addRow(new Object[] {u.getUserId(), u.getUsername(), u.getFullName(), u.getPhone(),
                    u.getEmail() == null ? "" : u.getEmail(), u.getRoleName(), u.isActive() ? "Hoạt động" : "Đã khóa"});
        }
    }

    /** Locks the selected account, or unlocks it, after the admin confirms. */
    private void toggle() {
        // -1 = no row selected
        int row = table.getSelectedRow();
        if (row < 0) {
            // "please select a user"
            UI.info(this, "Hãy chọn một người dùng");
            return;
        }
        // the table cannot be sorted, so the row number is also the index in the list
        User u = users.get(row);
        // "Khóa" = lock, "Mở khóa" = unlock
        String action = u.isActive() ? "Khóa" : "Mở khóa";
        // Yes / No question: "Lock account xyz?"
        if (!UI.confirm(this, action + " tài khoản " + u.getUsername() + "?")) {
            return;
        }
        // the Controller refuses if the admin selected his own account
        try {
            adminController.toggleUser(u);
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
