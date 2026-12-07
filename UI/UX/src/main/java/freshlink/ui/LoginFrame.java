package freshlink.ui;

import freshlink.controller.AuthController;
import freshlink.controller.ShopException;
import freshlink.database.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * The first window: log in, or open the sign-up dialog.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. The user types a user name
 * and password and presses "Đăng nhập" (Log in). The window can also open the sign-up form
 * ({@link RegisterDialog}) and the database settings ({@link DatabaseDialog}).</p>
 *
 * <p>Controller used: {@code AuthController.login(...)}. The controller checks the password
 * (hash + salt) and returns a {@code User} object; this window never reads the users table itself.
 * The returned object is a Customer, an Admin or a Shipper, and {@link MainFrame} builds its
 * tabs from it.</p>
 *
 * <p>Concepts shown: inheritance ({@code extends JFrame}), implementing an interface
 * ({@code implements ActionListener}: this window is itself the listener of its buttons),
 * {@code e.getSource()} to know which button was pressed, BorderLayout / GridLayout /
 * GridBagLayout / FlowLayout, a modal dialog, exception handling.</p>
 */
public class LoginFrame extends JFrame implements ActionListener {

    /** Controller tier object that does the login and the sign-up. */
    private final AuthController auth = new AuthController();
    /** Text box for the user name. */
    private final JTextField usernameField = new JTextField(20);
    /** Password box (shows dots instead of letters). */
    private final JPasswordField passwordField = new JPasswordField(20);
    /** "Đăng nhập" = "Log in". */
    private final JButton loginButton = UI.button("Đăng nhập");
    /** "Tạo tài khoản mới" = "Create a new account". */
    private final JButton registerButton = UI.plainButton("Tạo tài khoản mới");
    /** "Cài đặt CSDL" = "Database settings". */
    private final JButton settingsButton = UI.plainButton("Cài đặt CSDL");

    /** Builds the login window: a green banner on the left and the login form on the right. */
    public LoginFrame() {
        // window title: "FreshLink - Log in"
        super("FreshLink - Đăng nhập");
        // closing this window ends the program
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // left: green banner
        // GridLayout(3, 1) = 3 rows, 1 column: empty space, logo, slogan
        JPanel banner = new JPanel(new GridLayout(3, 1));
        banner.setBackground(UI.GREEN);
        banner.setBorder(UI.padding(30));
        banner.setPreferredSize(new Dimension(330, 400));
        JLabel logo = new JLabel("FreshLink", SwingConstants.CENTER);
        logo.setFont(UI.font(Font.BOLD, 40));
        logo.setForeground(Color.WHITE);
        // Slogan: "Fresh market online / Home delivery in a chosen time slot".
        // Swing labels understand simple HTML, used here for the line break.
        JLabel slogan = new JLabel("<html><center>Chợ tươi online<br>Giao tận nhà theo khung giờ</center></html>",
                SwingConstants.CENTER);
        slogan.setFont(UI.font(Font.PLAIN, 17));
        slogan.setForeground(new Color(0xD7F5E1));
        banner.add(new JLabel());
        banner.add(logo);
        banner.add(slogan);

        // right: the form
        // GridBagLayout: every component gets a cell (column x, row y) from UI.gbc(x, y)
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(UI.padding(30));
        GridBagConstraints g = UI.gbc(0, 0);
        form.add(UI.title("Đăng nhập"), g);
        // "Tên đăng nhập" = "User name", "Mật khẩu" = "Password"
        form.add(new JLabel("Tên đăng nhập"), UI.gbc(0, 1));
        form.add(usernameField, UI.gbc(0, 2));
        form.add(new JLabel("Mật khẩu"), UI.gbc(0, 3));
        form.add(passwordField, UI.gbc(0, 4));
        form.add(loginButton, UI.gbc(0, 5));
        // a row with the two small buttons (sign up, database settings)
        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        links.setOpaque(false);
        links.add(registerButton);
        links.add(settingsButton);
        form.add(links, UI.gbc(0, 6));
        // "Tài khoản mẫu" = "Demo accounts" (from the sample data), shown in grey for the demo
        JLabel demo = new JLabel("<html><font color='#6B7280'>Tài khoản mẫu: lan.nguyen / Fresh@123<br>"
                + "admin / Admin@123 &nbsp; shipper1 / Ship@123</font></html>");
        demo.setBorder(BorderFactory.createEmptyBorder(15, 0, 0, 0));
        form.add(demo, UI.gbc(0, 7));

        // Event handling: every button sends its click to actionPerformed() below
        loginButton.addActionListener(this);      // this class is the listener
        passwordField.addActionListener(this);    // Enter in the password box also logs in
        registerButton.addActionListener(this);
        settingsButton.addActionListener(this);

        // The JFrame uses BorderLayout: banner on the left (WEST), form in the middle (CENTER)
        add(banner, BorderLayout.WEST);
        add(form, BorderLayout.CENTER);
        // pack() makes the window just big enough for its content
        pack();
        setResizable(false);
        // null = center the window on the screen
        setLocationRelativeTo(null);
        // pressing Enter anywhere in the window presses the login button
        getRootPane().setDefaultButton(loginButton);
    }

    /**
     * Called by Swing when one of the buttons is pressed (Lecture 8: event handling).
     *
     * @param e the event; e.getSource() tells which component was used
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == registerButton) {
            // "Create a new account": open the sign-up form. It is modal, so the next line
            // runs only after the dialog is closed.
            RegisterDialog dialog = new RegisterDialog(this);
            dialog.setVisible(true);
            if (dialog.getUsername() != null) {
                // the account was created: fill in its user name so the user only types the password
                usernameField.setText(dialog.getUsername());
                passwordField.requestFocus();
            }
        } else if (e.getSource() == settingsButton) {
            // "Database settings"
            new DatabaseDialog(this, null).setVisible(true);
        } else {
            // the login button, or Enter in the password box
            login();
        }
    }

    /** Asks the Controller to log in; on success opens the main window and closes this one. */
    private void login() {
        try {
            // Controller call: checks user name, password and that the account is not locked.
            // getPassword() returns char[] (safer than String), so it is turned into a String here.
            User user = auth.login(usernameField.getText(), new String(passwordField.getPassword()));
            // The main window shows the tabs of this user's role (customer / admin / shipper)
            new MainFrame(user).setVisible(true);
            // close the login window
            dispose();
        } catch (ShopException ex) {
            // wrong user name or password, locked account, database problem: show the message
            UI.error(this, ex);
            passwordField.setText("");
        }
    }
}
