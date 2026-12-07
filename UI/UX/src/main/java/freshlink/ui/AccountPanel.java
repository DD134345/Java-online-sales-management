package freshlink.ui;

import freshlink.controller.AccountController;
import freshlink.controller.AuthController;
import freshlink.controller.ShopException;
import freshlink.database.model.Address;
import freshlink.database.model.User;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;

/**
 * Profile, password and (for customers) the saved delivery addresses.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. The tab "Tài khoản" ("Account"), used by
 * every role. It calls AccountController (profile, address book) and AuthController (password).
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - polymorphism: user.canShop() decides if the address book is built (true only for a Customer);
 * - JPasswordField: getPassword() returns a char[] (not a String), turned into a String here;
 * - a static method (showAddAddressDialog) that other screens reuse (CheckoutDialog calls it too);
 * - a private static helper (addRow) to avoid repeating the GridBagLayout code.
 */
public class AccountPanel extends JPanel implements Refreshable {

    private final AccountController accountController = new AccountController();   // profile + addresses
    private final AuthController authController = new AuthController();            // change password
    private final User user;                                                       // the logged-in user
    // profile fields
    private final JTextField nameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    // password fields (the typed characters are hidden)
    private final JPasswordField oldPassword = new JPasswordField(22);
    private final JPasswordField newPassword = new JPasswordField(22);
    private final JPasswordField confirmPassword = new JPasswordField(22);
    // address book; columns: receiver, phone, address, default
    private final JTable addressTable = UI.table("Người nhận", "Điện thoại", "Địa chỉ", "Mặc định");
    // row i of the address table = addresses.get(i)
    private ArrayList<Address> addresses = new ArrayList<>();

    /**
     * Builds the account screen.
     *
     * @param user the logged-in user (Customer, Admin or Shipper)
     */
    public AccountPanel(User user) {
        super(new BorderLayout(10, 10));
        this.user = user;
        setBorder(UI.padding(10));

        // ---- box 1: "Thông tin cá nhân" (personal information) - name, e-mail, phone + save button ----
        JPanel profile = new JPanel(new GridBagLayout());
        profile.setBorder(UI.titled("Thông tin cá nhân - " + user.getUsername() + " (" + user.getRoleName() + ")"));
        addRow(profile, 0, "Họ và tên", nameField);
        addRow(profile, 1, "Email", emailField);
        addRow(profile, 2, "Số điện thoại", phoneField);
        JButton saveProfile = UI.button("Lưu thông tin");   // "save information"
        saveProfile.addActionListener(e -> saveProfile());
        profile.add(saveProfile, UI.gbc(1, 3));

        // ---- box 2: "Đổi mật khẩu" (change password) - current, new, repeat ----
        JPanel password = new JPanel(new GridBagLayout());
        password.setBorder(UI.titled("Đổi mật khẩu"));
        addRow(password, 0, "Mật khẩu hiện tại", oldPassword);
        addRow(password, 1, "Mật khẩu mới", newPassword);
        addRow(password, 2, "Nhập lại", confirmPassword);
        JButton savePassword = UI.button("Đổi mật khẩu");
        savePassword.addActionListener(e -> changePassword());
        password.add(savePassword, UI.gbc(1, 3));

        // the two boxes side by side (GridLayout 1 row x 2 columns) at the top
        JPanel top = new JPanel(new GridLayout(1, 2, 10, 0));
        top.add(profile);
        top.add(password);
        add(top, BorderLayout.NORTH);

        if (user.canShop()) {   // only customers have delivery addresses
            // ---- box 3: "Sổ địa chỉ giao hàng" (delivery address book) ----
            UI.widths(addressTable, 150, 100, 520, 70);
            JPanel book = new JPanel(new BorderLayout());
            book.setBorder(UI.titled("Sổ địa chỉ giao hàng"));
            book.add(UI.scroll(addressTable), BorderLayout.CENTER);
            // buttons: add address, make default, delete
            JButton add = UI.button("+ Thêm địa chỉ");
            JButton makeDefault = UI.plainButton("Đặt làm mặc định");
            JButton delete = UI.plainButton("Xóa");
            // add: open the shared form; reload the table if something was saved
            add.addActionListener(e -> {
                if (showAddAddressDialog(this)) {
                    refresh();
                }
            });
            // false = make default, true = delete
            makeDefault.addActionListener(e -> changeAddress(false));
            delete.addActionListener(e -> changeAddress(true));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            buttons.add(add);
            buttons.add(makeDefault);
            buttons.add(delete);
            book.add(buttons, BorderLayout.SOUTH);
            add(book, BorderLayout.CENTER);
        }
    }

    /**
     * Helper: adds a label in column 0 and a field in column 1 of a GridBagLayout row.
     *
     * @param panel the form
     * @param row   the row number
     * @param label the label text
     * @param field the input component
     */
    private static void addRow(JPanel panel, int row, String label, Component field) {
        panel.add(new JLabel(label), UI.gbc(0, row));
        panel.add(field, UI.gbc(1, row));
    }

    /** From Refreshable: fills the profile fields and (for customers) reloads the address book. */
    @Override
    public void refresh() {
        // profile: values of the User object (an empty field when there is no e-mail)
        nameField.setText(user.getFullName());
        emailField.setText(user.getEmail() == null ? "" : user.getEmail());
        phoneField.setText(user.getPhone());
        // admins and shippers have no address book
        if (!user.canShop()) {
            return;
        }
        try {
            // reload the addresses and rebuild the table ("Mặc định" = default)
            addresses = accountController.getAddresses();
            UI.model(addressTable).setRowCount(0);
            for (Address a : addresses) {
                UI.model(addressTable).addRow(new Object[] {a.getReceiverName(), a.getPhone(), a.getFullAddress(),
                        a.isDefault() ? "Mặc định" : ""});
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** "Lưu thông tin": the Controller validates and saves name, e-mail and phone. */
    private void saveProfile() {
        try {
            accountController.updateProfile(nameField.getText(), emailField.getText(), phoneField.getText().trim());
            UI.info(this, "Đã lưu thông tin");   // "information saved"
        } catch (ShopException e) {
            // e.g. empty name, wrong phone format, phone used by another account
            UI.error(this, e);
        }
    }

    /** "Đổi mật khẩu": AuthController checks the old password and saves a new hash + salt. */
    private void changePassword() {
        try {
            // getPassword() gives a char[]; new String(...) turns it into a String
            authController.changePassword(new String(oldPassword.getPassword()), new String(newPassword.getPassword()),
                    new String(confirmPassword.getPassword()));
            // empty the three fields after success
            oldPassword.setText("");
            newPassword.setText("");
            confirmPassword.setText("");
            UI.info(this, "Đã đổi mật khẩu");   // "password changed"
        } catch (ShopException e) {
            // wrong current password, too short, the two new passwords differ
            UI.error(this, e);
        }
    }

    /**
     * Makes the selected address the default, or deletes it.
     *
     * @param delete true = delete, false = make default
     */
    private void changeAddress(boolean delete) {
        int row = addressTable.getSelectedRow();
        // nothing selected -> "please select an address"
        if (row < 0) {
            UI.info(this, "Hãy chọn một địa chỉ");
            return;
        }
        try {
            if (delete) {
                // ask first: "delete this address?"
                if (UI.confirm(this, "Xóa địa chỉ này?")) {
                    accountController.delete(addresses.get(row));
                }
            } else {
                accountController.setDefault(addresses.get(row));
            }
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /**
     * Asks for a new address in a small form. Returns true if an address was saved.
     * static: it does not need an AccountPanel object, so CheckoutDialog can call it too.
     *
     * @param parent the window or panel the dialog belongs to
     * @return true if an address was saved, false if the user cancelled
     */
    public static boolean showAddAddressDialog(Component parent) {
        // input fields; the city is pre-filled with "TP. Hồ Chí Minh" (Ho Chi Minh City)
        JTextField name = new JTextField(22);
        JTextField phone = new JTextField(22);
        JTextField street = new JTextField(22);
        JTextField ward = new JTextField(22);
        JTextField district = new JTextField(22);
        JTextField city = new JTextField("TP. Hồ Chí Minh", 22);
        JCheckBox isDefault = new JCheckBox("Đặt làm địa chỉ mặc định");   // "make it the default address"
        // labels: receiver, phone, house number + street, ward, district, province / city
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Người nhận", "Số điện thoại", "Số nhà, đường", "Phường/Xã", "Quận/Huyện", "Tỉnh/Thành phố"};
        JTextField[] fields = {name, phone, street, ward, district, city};
        for (int i = 0; i < labels.length; i++) {
            addRow(form, i, labels[i], fields[i]);
        }
        // the check box goes in the last row, under the fields
        GridBagConstraints g = UI.gbc(1, labels.length);
        form.add(isDefault, g);
        // OK / Cancel dialog "Thêm địa chỉ giao hàng" (add delivery address);
        // the loop shows the form again after an error so the user can fix it
        while (JOptionPane.showConfirmDialog(parent, form, "Thêm địa chỉ giao hàng",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                // the Controller validates (required fields, phone format) and saves
                new AccountController().addAddress(name.getText(), phone.getText().trim(), street.getText(),
                        ward.getText(), district.getText(), city.getText(), isDefault.isSelected());
                return true;
            } catch (ShopException e) {
                UI.error(parent, e);   // show the problem and open the form again
            }
        }
        // Cancel was pressed
        return false;
    }
}
