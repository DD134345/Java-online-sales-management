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

/**
 * Sign-up form for a new customer.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. Opened from the
 * {@link LoginFrame} with the button "Tạo tài khoản mới" (Create a new account). The user fills
 * in user name, password (twice), full name, phone and e-mail.</p>
 *
 * <p>Controller used: {@code AuthController.register(...)}. All checks (user name free, password
 * at least 8 characters, both passwords equal, phone number format, ...) are done in the
 * Controller tier; this dialog only collects the text and shows the error message if a check fails.</p>
 *
 * <p>Concepts shown: inheritance ({@code extends JDialog}), a modal dialog (the login window
 * waits until it is closed), arrays of labels and components filled in a loop, lambda
 * expressions as ActionListeners, GridBagLayout.</p>
 */
public class RegisterDialog extends JDialog {

    /** Controller tier object that creates the account. */
    private final AuthController auth = new AuthController();
    /** User name box. */
    private final JTextField usernameField = new JTextField(22);
    /** Password box. */
    private final JPasswordField passwordField = new JPasswordField(22);
    /** Box to type the password a second time. */
    private final JPasswordField confirmField = new JPasswordField(22);
    /** Full name box. */
    private final JTextField nameField = new JTextField(22);
    /** Phone number box. */
    private final JTextField phoneField = new JTextField(22);
    /** E-mail box (optional). */
    private final JTextField emailField = new JTextField(22);
    private String username;   // set when the account was created

    /**
     * Builds the sign-up form.
     *
     * @param owner the login window (the dialog is centered on it and blocks it while open)
     */
    public RegisterDialog(JFrame owner) {
        // "FreshLink - Tạo tài khoản" = "Create account"; true = modal
        super(owner, "FreshLink - Tạo tài khoản", true);
        // the form: labels in column 0, input boxes in column 1
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        // "Tạo tài khoản khách hàng" = "Create a customer account"
        form.add(UI.title("Tạo tài khoản khách hàng"), UI.gbc(1, 0));
        // Labels: user name *, password * (at least 8 characters), type the password again *,
        // full name *, phone number *, e-mail.  * = required
        String[] labels = {"Tên đăng nhập *", "Mật khẩu * (ít nhất 8 ký tự)", "Nhập lại mật khẩu *",
                "Họ và tên *", "Số điện thoại *", "Email"};
        javax.swing.JComponent[] fields = {usernameField, passwordField, confirmField, nameField, phoneField, emailField};
        // one row per field: the label on the left, the box on the right
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i + 1));
            form.add(fields[i], UI.gbc(1, i + 1));
        }
        // "Tạo tài khoản" = "Create account", "Hủy" = "Cancel"
        JButton createButton = UI.button("Tạo tài khoản");
        JButton cancelButton = UI.plainButton("Hủy");
        // Listeners written as lambdas: e -> create() is a short form of an ActionListener object
        createButton.addActionListener(e -> create());
        cancelButton.addActionListener(e -> dispose());
        // buttons in a row at the bottom right
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(createButton);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        // Enter presses "Create account"
        getRootPane().setDefaultButton(createButton);
        pack();
        setLocationRelativeTo(owner);
    }

    /** Sends the form to the Controller; closes the dialog when the account was created. */
    private void create() {
        try {
            // Controller call: validates every field and saves the new customer
            auth.register(usernameField.getText(), new String(passwordField.getPassword()),
                    new String(confirmField.getPassword()), nameField.getText(), emailField.getText(),
                    phoneField.getText().trim());
            // remember the user name so LoginFrame can fill it in
            username = usernameField.getText().trim();
            // "Account created. Please log in."
            UI.info(this, "Tạo tài khoản thành công. Mời bạn đăng nhập.");
            dispose();
        } catch (ShopException e) {
            // a check failed (e.g. user name already taken): show why, keep the dialog open
            UI.error(this, e);
        }
    }

    /**
     * The user name of the new account.
     *
     * @return the user name, or null if no account was created (dialog cancelled)
     */
    public String getUsername() {
        return username;
    }
}
