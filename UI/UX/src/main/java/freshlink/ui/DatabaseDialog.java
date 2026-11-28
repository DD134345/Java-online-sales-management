package freshlink.ui;

import freshlink.controller.SetupController;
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

/** Database settings: where PostgreSQL is, user and password; can create the tables with sample data. */
public class DatabaseDialog extends JDialog {

    private final SetupController setup = new SetupController();
    private final JTextField urlField = new JTextField(30);
    private final JTextField userField = new JTextField(30);
    private final JPasswordField passwordField = new JPasswordField(30);
    private final JLabel statusLabel = new JLabel(" ");

    public DatabaseDialog(JFrame owner, String error) {
        super(owner, "FreshLink - Cài đặt cơ sở dữ liệu", true);
        urlField.setText(setup.getUrl());
        userField.setText(setup.getUser());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        form.add(UI.title("Kết nối PostgreSQL"), UI.gbc(0, 0));
        form.add(new JLabel("Địa chỉ (JDBC URL):"), UI.gbc(0, 1));
        form.add(urlField, UI.gbc(1, 1));
        form.add(new JLabel("Người dùng:"), UI.gbc(0, 2));
        form.add(userField, UI.gbc(1, 2));
        form.add(new JLabel("Mật khẩu:"), UI.gbc(0, 3));
        form.add(passwordField, UI.gbc(1, 3));
        java.awt.GridBagConstraints g = UI.gbc(0, 4);
        g.gridwidth = 2;
        form.add(statusLabel, g);
        if (error != null) {
            statusLabel.setText("<html><font color='#D32F2F'>Chưa kết nối được: " + error + "</font></html>");
        } else {
            statusLabel.setText("<html>Đã kết nối, nhưng chưa có bảng dữ liệu của FreshLink (hoặc là bảng của phiên bản cũ). Bấm \"Tạo dữ liệu mẫu\".</html>");
        }

        JButton testButton = UI.plainButton("Lưu và kiểm tra");
        JButton createButton = UI.button("Tạo dữ liệu mẫu");
        JButton closeButton = UI.plainButton("Đóng");
        testButton.addActionListener(e -> saveAndTest());
        createButton.addActionListener(e -> createData());
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(testButton);
        buttons.add(createButton);
        buttons.add(closeButton);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private boolean saveAndTest() {
        try {
            setup.saveSettings(urlField.getText(), userField.getText(), new String(passwordField.getPassword()));
        } catch (ShopException e) {
            UI.error(this, e);
            return false;
        }
        String error = setup.testConnection();
        if (error != null) {
            statusLabel.setText("<html><font color='#D32F2F'>Lỗi: " + error + "</font></html>");
            return false;
        }
        statusLabel.setText("<html><font color='#0A8F3C'>Kết nối thành công. Cài đặt đã được lưu.</font></html>");
        return true;
    }

    private void createData() {
        if (!saveAndTest()) {
            return;
        }
        if (!UI.confirm(this, "Tạo lại toàn bộ bảng và dữ liệu mẫu? Dữ liệu cũ sẽ bị xóa.")) {
            return;
        }
        try {
            setup.createSampleDatabase();
            UI.info(this, "Đã tạo dữ liệu mẫu.\nTài khoản: admin / Admin@123, lan.nguyen / Fresh@123, shipper1 / Ship@123");
            dispose();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
