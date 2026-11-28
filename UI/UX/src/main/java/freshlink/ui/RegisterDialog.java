package freshlink.ui;

import freshlink.controller.AuthController;
import freshlink.controller.ShopException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;

/** Sign-up form for a new customer. */
public class RegisterDialog extends JDialog {

    private final AuthController auth = new AuthController();
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmField = new JPasswordField(22);
    private final JTextField nameField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private String username;   // set when the account was created

    public RegisterDialog(JFrame owner) {
        super(owner, "FreshLink - Tạo tài khoản", true);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        form.add(UI.title("Tạo tài khoản khách hàng"), UI.gbc(1, 0));
        String[] labels = {"Tên đăng nhập *", "Mật khẩu * (ít nhất 8 ký tự)", "Nhập lại mật khẩu *",
                "Họ và tên *", "Số điện thoại *", "Email"};
        javax.swing.JComponent[] fields = {usernameField, passwordField, confirmField, nameField, phoneField, emailField};
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i + 1));
            form.add(fields[i], UI.gbc(1, i + 1));
        }
        JButton createButton = UI.button("Tạo tài khoản");
        JButton cancelButton = UI.plainButton("Hủy");
        createButton.addActionListener(e -> create());
        cancelButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(createButton);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(createButton);
        pack();
        setLocationRelativeTo(owner);
    }

    private void create() {
        try {
            auth.register(usernameField.getText(), new String(passwordField.getPassword()),
                    new String(confirmField.getPassword()), nameField.getText(), emailField.getText(),
                    phoneField.getText().trim());
            username = usernameField.getText().trim();
            UI.info(this, "Tạo tài khoản thành công. Mời bạn đăng nhập.");
            dispose();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    public String getUsername() {
        return username;
    }
}
