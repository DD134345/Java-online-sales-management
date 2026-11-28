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

/** Profile, password and (for customers) the saved delivery addresses. */
public class AccountPanel extends JPanel implements Refreshable {

    private final AccountController accountController = new AccountController();
    private final AuthController authController = new AuthController();
    private final User user;
    private final JTextField nameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JPasswordField oldPassword = new JPasswordField(22);
    private final JPasswordField newPassword = new JPasswordField(22);
    private final JPasswordField confirmPassword = new JPasswordField(22);
    private final JTable addressTable = UI.table("Người nhận", "Điện thoại", "Địa chỉ", "Mặc định");
    private ArrayList<Address> addresses = new ArrayList<>();

    public AccountPanel(User user) {
        super(new BorderLayout(10, 10));
        this.user = user;
        setBorder(UI.padding(10));

        JPanel profile = new JPanel(new GridBagLayout());
        profile.setBorder(UI.titled("Thông tin cá nhân - " + user.getUsername() + " (" + user.getRoleName() + ")"));
        addRow(profile, 0, "Họ và tên", nameField);
        addRow(profile, 1, "Email", emailField);
        addRow(profile, 2, "Số điện thoại", phoneField);
        JButton saveProfile = UI.button("Lưu thông tin");
        saveProfile.addActionListener(e -> saveProfile());
        profile.add(saveProfile, UI.gbc(1, 3));

        JPanel password = new JPanel(new GridBagLayout());
        password.setBorder(UI.titled("Đổi mật khẩu"));
        addRow(password, 0, "Mật khẩu hiện tại", oldPassword);
        addRow(password, 1, "Mật khẩu mới", newPassword);
        addRow(password, 2, "Nhập lại", confirmPassword);
        JButton savePassword = UI.button("Đổi mật khẩu");
        savePassword.addActionListener(e -> changePassword());
        password.add(savePassword, UI.gbc(1, 3));

        JPanel top = new JPanel(new GridLayout(1, 2, 10, 0));
        top.add(profile);
        top.add(password);
        add(top, BorderLayout.NORTH);

        if (user.canShop()) {   // only customers have delivery addresses
            UI.widths(addressTable, 150, 100, 520, 70);
            JPanel book = new JPanel(new BorderLayout());
            book.setBorder(UI.titled("Sổ địa chỉ giao hàng"));
            book.add(UI.scroll(addressTable), BorderLayout.CENTER);
            JButton add = UI.button("+ Thêm địa chỉ");
            JButton makeDefault = UI.plainButton("Đặt làm mặc định");
            JButton delete = UI.plainButton("Xóa");
            add.addActionListener(e -> {
                if (showAddAddressDialog(this)) {
                    refresh();
                }
            });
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

    private static void addRow(JPanel panel, int row, String label, Component field) {
        panel.add(new JLabel(label), UI.gbc(0, row));
        panel.add(field, UI.gbc(1, row));
    }

    @Override
    public void refresh() {
        nameField.setText(user.getFullName());
        emailField.setText(user.getEmail() == null ? "" : user.getEmail());
        phoneField.setText(user.getPhone());
        if (!user.canShop()) {
            return;
        }
        try {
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

    private void saveProfile() {
        try {
            accountController.updateProfile(nameField.getText(), emailField.getText(), phoneField.getText().trim());
            UI.info(this, "Đã lưu thông tin");
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void changePassword() {
        try {
            authController.changePassword(new String(oldPassword.getPassword()), new String(newPassword.getPassword()),
                    new String(confirmPassword.getPassword()));
            oldPassword.setText("");
            newPassword.setText("");
            confirmPassword.setText("");
            UI.info(this, "Đã đổi mật khẩu");
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void changeAddress(boolean delete) {
        int row = addressTable.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một địa chỉ");
            return;
        }
        try {
            if (delete) {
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

    /** Asks for a new address in a small form. Returns true if an address was saved. */
    public static boolean showAddAddressDialog(Component parent) {
        JTextField name = new JTextField(22);
        JTextField phone = new JTextField(22);
        JTextField street = new JTextField(22);
        JTextField ward = new JTextField(22);
        JTextField district = new JTextField(22);
        JTextField city = new JTextField("TP. Hồ Chí Minh", 22);
        JCheckBox isDefault = new JCheckBox("Đặt làm địa chỉ mặc định");
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Người nhận", "Số điện thoại", "Số nhà, đường", "Phường/Xã", "Quận/Huyện", "Tỉnh/Thành phố"};
        JTextField[] fields = {name, phone, street, ward, district, city};
        for (int i = 0; i < labels.length; i++) {
            addRow(form, i, labels[i], fields[i]);
        }
        GridBagConstraints g = UI.gbc(1, labels.length);
        form.add(isDefault, g);
        while (JOptionPane.showConfirmDialog(parent, form, "Thêm địa chỉ giao hàng",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                new AccountController().addAddress(name.getText(), phone.getText().trim(), street.getText(),
                        ward.getText(), district.getText(), city.getText(), isDefault.isSelected());
                return true;
            } catch (ShopException e) {
                UI.error(parent, e);   // show the problem and open the form again
            }
        }
        return false;
    }
}
