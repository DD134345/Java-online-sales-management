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

/**
 * Database settings: where PostgreSQL is, user and password; can create the tables with sample data.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. {@link App} opens this dialog
 * automatically when the database cannot be reached or the tables do not exist yet; the user can
 * also open it from the login window ("Cài đặt CSDL").</p>
 *
 * <p>Controller used: {@code SetupController} (save the settings into db.properties, test the
 * connection, create the tables and the sample data). The dialog never opens a connection
 * itself; it only shows the result the controller returns.</p>
 *
 * <p>Concepts shown: inheritance ({@code extends JDialog}), a modal dialog, lambda listeners,
 * GridBagLayout with a cell that spans 2 columns, HTML text in a JLabel for colored messages.</p>
 */
public class DatabaseDialog extends JDialog {

    /** Controller tier object for the database settings. */
    private final SetupController setup = new SetupController();
    /** JDBC address, e.g. jdbc:postgresql://localhost:5432/freshlink. */
    private final JTextField urlField = new JTextField(30);
    /** PostgreSQL user name. */
    private final JTextField userField = new JTextField(30);
    /** PostgreSQL password. */
    private final JPasswordField passwordField = new JPasswordField(30);
    /** Line that shows the result of the last check (red = error, green = OK). */
    private final JLabel statusLabel = new JLabel(" ");

    /**
     * Builds the dialog.
     *
     * @param owner the window it belongs to (null when opened at program start, before any window)
     * @param error the connection error found at start, or null if the connection worked
     *              but the tables are missing
     */
    public DatabaseDialog(JFrame owner, String error) {
        // "Cài đặt cơ sở dữ liệu" = "Database settings"; true = modal
        super(owner, "FreshLink - Cài đặt cơ sở dữ liệu", true);
        // fill the boxes with the current settings (read by the controller)
        urlField.setText(setup.getUrl());
        userField.setText(setup.getUser());

        // the form: labels in column 0, boxes in column 1
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(UI.padding(15));
        // "Kết nối PostgreSQL" = "PostgreSQL connection"
        form.add(UI.title("Kết nối PostgreSQL"), UI.gbc(0, 0));
        // "Địa chỉ" = "Address", "Người dùng" = "User", "Mật khẩu" = "Password"
        form.add(new JLabel("Địa chỉ (JDBC URL):"), UI.gbc(0, 1));
        form.add(urlField, UI.gbc(1, 1));
        form.add(new JLabel("Người dùng:"), UI.gbc(0, 2));
        form.add(userField, UI.gbc(1, 2));
        form.add(new JLabel("Mật khẩu:"), UI.gbc(0, 3));
        form.add(passwordField, UI.gbc(1, 3));
        // the status line spans both columns
        java.awt.GridBagConstraints g = UI.gbc(0, 4);
        g.gridwidth = 2;
        form.add(statusLabel, g);
        if (error != null) {
            // "Chưa kết nối được" = "Could not connect yet: <error>" (in red)
            statusLabel.setText("<html><font color='#D32F2F'>Chưa kết nối được: " + error + "</font></html>");
        } else {
            // "Connected, but the FreshLink tables do not exist yet (or are from an old version).
            //  Press 'Create sample data'."
            statusLabel.setText("<html>Đã kết nối, nhưng chưa có bảng dữ liệu của FreshLink (hoặc là bảng của phiên bản cũ). Bấm \"Tạo dữ liệu mẫu\".</html>");
        }

        // "Lưu và kiểm tra" = "Save and test", "Tạo dữ liệu mẫu" = "Create sample data", "Đóng" = "Close"
        JButton testButton = UI.plainButton("Lưu và kiểm tra");
        JButton createButton = UI.button("Tạo dữ liệu mẫu");
        JButton closeButton = UI.plainButton("Đóng");
        // lambda listeners: each button calls one method of this class
        testButton.addActionListener(e -> saveAndTest());
        createButton.addActionListener(e -> createData());
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(testButton);
        buttons.add(createButton);
        buttons.add(closeButton);

        // assemble the dialog: form in the centre, buttons at the bottom; pack() sizes the window
        // to its content and setLocationRelativeTo centres it on the owner window
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Saves the typed settings and tests the connection.
     *
     * @return true if the connection works with the new settings
     */
    private boolean saveAndTest() {
        try {
            // Controller call: checks the URL format and writes db.properties
            setup.saveSettings(urlField.getText(), userField.getText(), new String(passwordField.getPassword()));
        } catch (ShopException e) {
            UI.error(this, e);
            return false;
        }
        // Controller call: try to connect; null = success, otherwise the error text
        String error = setup.testConnection();
        if (error != null) {
            // "Lỗi" = "Error" (red)
            statusLabel.setText("<html><font color='#D32F2F'>Lỗi: " + error + "</font></html>");
            return false;
        }
        // "Connected. The settings were saved." (green)
        statusLabel.setText("<html><font color='#0A8F3C'>Kết nối thành công. Cài đặt đã được lưu.</font></html>");
        return true;
    }

    /** Creates all tables and the sample data (after saving the settings and asking the user). */
    private void createData() {
        // first make sure the connection works
        if (!saveAndTest()) {
            return;
        }
        // "Create all tables and the sample data again? The old data will be deleted."
        if (!UI.confirm(this, "Tạo lại toàn bộ bảng và dữ liệu mẫu? Dữ liệu cũ sẽ bị xóa.")) {
            return;
        }
        try {
            // Controller call: runs schema.sql and seed.sql in the Database tier
            setup.createSampleDatabase();
            // "Sample data created. Accounts: ..."
            UI.info(this, "Đã tạo dữ liệu mẫu.\nTài khoản: admin / Admin@123, lan.nguyen / Fresh@123, shipper1 / Ship@123");
            dispose();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
