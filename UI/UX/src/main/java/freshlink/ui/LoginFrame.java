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

/** The first window: log in, or open the sign-up dialog. */
public class LoginFrame extends JFrame implements ActionListener {

    private final AuthController auth = new AuthController();
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = UI.button("Đăng nhập");
    private final JButton registerButton = UI.plainButton("Tạo tài khoản mới");
    private final JButton settingsButton = UI.plainButton("Cài đặt CSDL");

    public LoginFrame() {
        super("FreshLink - Đăng nhập");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // left: green banner
        JPanel banner = new JPanel(new GridLayout(3, 1));
        banner.setBackground(UI.GREEN);
        banner.setBorder(UI.padding(30));
        banner.setPreferredSize(new Dimension(330, 400));
        JLabel logo = new JLabel("FreshLink", SwingConstants.CENTER);
        logo.setFont(UI.font(Font.BOLD, 40));
        logo.setForeground(Color.WHITE);
        JLabel slogan = new JLabel("<html><center>Chợ tươi online<br>Giao tận nhà theo khung giờ</center></html>",
                SwingConstants.CENTER);
        slogan.setFont(UI.font(Font.PLAIN, 17));
        slogan.setForeground(new Color(0xD7F5E1));
        banner.add(new JLabel());
        banner.add(logo);
        banner.add(slogan);

        // right: the form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(UI.padding(30));
        GridBagConstraints g = UI.gbc(0, 0);
        form.add(UI.title("Đăng nhập"), g);
        form.add(new JLabel("Tên đăng nhập"), UI.gbc(0, 1));
        form.add(usernameField, UI.gbc(0, 2));
        form.add(new JLabel("Mật khẩu"), UI.gbc(0, 3));
        form.add(passwordField, UI.gbc(0, 4));
        form.add(loginButton, UI.gbc(0, 5));
        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        links.setOpaque(false);
        links.add(registerButton);
        links.add(settingsButton);
        form.add(links, UI.gbc(0, 6));
        JLabel demo = new JLabel("<html><font color='#6B7280'>Tài khoản mẫu: lan.nguyen / Fresh@123<br>"
                + "admin / Admin@123 &nbsp; shipper1 / Ship@123</font></html>");
        demo.setBorder(BorderFactory.createEmptyBorder(15, 0, 0, 0));
        form.add(demo, UI.gbc(0, 7));

        loginButton.addActionListener(this);      // this class is the listener
        passwordField.addActionListener(this);    // Enter in the password box also logs in
        registerButton.addActionListener(this);
        settingsButton.addActionListener(this);

        add(banner, BorderLayout.WEST);
        add(form, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(loginButton);
    }

    /** Called by Swing when one of the buttons is pressed (Lecture 8: event handling). */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == registerButton) {
            RegisterDialog dialog = new RegisterDialog(this);
            dialog.setVisible(true);
            if (dialog.getUsername() != null) {
                usernameField.setText(dialog.getUsername());
                passwordField.requestFocus();
            }
        } else if (e.getSource() == settingsButton) {
            new DatabaseDialog(this, null).setVisible(true);
        } else {
            login();
        }
    }

    private void login() {
        try {
            User user = auth.login(usernameField.getText(), new String(passwordField.getPassword()));
            new MainFrame(user).setVisible(true);
            dispose();
        } catch (ShopException ex) {
            UI.error(this, ex);
            passwordField.setText("");
        }
    }
}
