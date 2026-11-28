package freshlink.ui;

import freshlink.controller.AuthController;
import freshlink.database.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * The main window after login. Its tabs come from user.getScreens(): the same code builds
 * the window of a customer, an admin or a shipper (polymorphism, Lecture 5).
 */
public class MainFrame extends JFrame {

    private final User user;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(User user) {
        super("FreshLink - " + user.getFullName());
        this.user = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        add(header(), BorderLayout.NORTH);
        for (String screen : user.getScreens()) {
            tabs.addTab(screen, createScreen(screen));
        }
        tabs.setFont(UI.font(Font.BOLD, 14));
        // each time a tab is opened its data is loaded again
        tabs.addChangeListener(e -> refreshSelectedTab());
        add(tabs, BorderLayout.CENTER);

        setSize(new Dimension(1200, 760));
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);
        refreshSelectedTab();
    }

    private JComponent header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UI.GREEN);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        JLabel logo = new JLabel("FreshLink");
        logo.setFont(UI.font(Font.BOLD, 26));
        logo.setForeground(Color.WHITE);
        bar.add(logo, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel who = new JLabel(user.getFullName() + "  |  " + user.getRoleName());
        who.setForeground(Color.WHITE);
        who.setFont(UI.font(Font.BOLD, 14));
        JButton logout = UI.plainButton("Đăng xuất");
        logout.addActionListener(e -> {
            new AuthController().logout();
            dispose();
            new LoginFrame().setVisible(true);
        });
        right.add(who);
        right.add(logout);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    /** Makes the panel for one tab name. */
    private JComponent createScreen(String name) {
        switch (name) {
            case "Cửa hàng":         return new ShopPanel(this);
            case "Giỏ hàng":         return new CartPanel(this);
            case "Đơn hàng của tôi": return new OrdersPanel();
            case "Hôm nay ăn gì?":   return new RecipePanel();
            case "Tài khoản":        return new AccountPanel(user);
            case "Quản lý đơn hàng": return new AdminOrderPanel();
            case "Sản phẩm":         return new AdminProductPanel();
            case "Mã giảm giá":      return new AdminVoucherPanel();
            case "Người dùng":       return new AdminUserPanel();
            case "Đơn cần giao":     return new ShipperPanel();
            default:                 return new JPanel();
        }
    }

    private void refreshSelectedTab() {
        Component c = tabs.getSelectedComponent();
        if (c instanceof Refreshable) {
            ((Refreshable) c).refresh();   // the panel's own refresh() runs
        }
    }

    /** Opens the tab with this name (e.g. the cart after "Đặt hàng"). */
    public void showTab(String name) {
        int i = tabs.indexOfTab(name);
        if (i >= 0) {
            tabs.setSelectedIndex(i);
        }
    }
}
