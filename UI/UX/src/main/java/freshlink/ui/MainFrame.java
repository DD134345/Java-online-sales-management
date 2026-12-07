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
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. Opened by {@link LoginFrame}
 * after a successful login. At the top there is a green header with the logo, the user's name
 * and role, and a "Đăng xuất" (Log out) button; below it a JTabbedPane with one tab per screen.</p>
 *
 * <p>Which tabs appear:</p>
 * <ul>
 *   <li>Customer: Shop, Cart, My orders, "What to eat today?" (recipes), Account.</li>
 *   <li>Admin: Order management, Products, Vouchers, Users.</li>
 *   <li>Shipper: Orders to deliver.</li>
 * </ul>
 * <p>The list comes from {@code user.getScreens()}. User is abstract and Customer, Admin and
 * Shipper each override getScreens(), so this class does not ask "which role is it?".</p>
 *
 * <p>Controller used: {@code AuthController.logout()}. Concepts shown: inheritance
 * ({@code extends JFrame}), polymorphism (getScreens(), and Refreshable.refresh() on the selected
 * tab), a switch on strings, ChangeListener as a lambda, BorderLayout.</p>
 */
public class MainFrame extends JFrame {

    /** The logged-in user (really a Customer, Admin or Shipper object). */
    private final User user;
    /** The tabs of the window. */
    private final JTabbedPane tabs = new JTabbedPane();

    /**
     * Builds the main window for a user.
     *
     * @param user the user returned by the login
     */
    public MainFrame(User user) {
        super("FreshLink - " + user.getFullName());
        this.user = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // green header bar at the top (NORTH)
        add(header(), BorderLayout.NORTH);
        // one tab per screen name of this user's role (dynamic method dispatch on getScreens())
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
        // load the data of the first tab, which is selected at the start
        refreshSelectedTab();
    }

    /**
     * Builds the green header bar: logo on the left, user name, role and log-out button on the right.
     *
     * @return the header panel
     */
    private JComponent header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UI.GREEN);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        JLabel logo = new JLabel("FreshLink");
        logo.setFont(UI.font(Font.BOLD, 26));
        logo.setForeground(Color.WHITE);
        bar.add(logo, BorderLayout.WEST);

        // right side: "<full name> | <role name>" and the log-out button
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel who = new JLabel(user.getFullName() + "  |  " + user.getRoleName());
        who.setForeground(Color.WHITE);
        who.setFont(UI.font(Font.BOLD, 14));
        // "Đăng xuất" = "Log out"
        JButton logout = UI.plainButton("Đăng xuất");
        // When the user logs out: the Controller clears the session, this window closes,
        // and a new login window opens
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

    /**
     * Makes the panel for one tab name.
     *
     * @param name the tab name from user.getScreens()
     * @return the panel shown in that tab
     */
    private JComponent createScreen(String name) {
        switch (name) {
            // customer tabs: Shop, Cart, My orders, What to eat today? (recipes), Account
            case "Cửa hàng":         return new ShopPanel(this);
            case "Giỏ hàng":         return new CartPanel(this);
            case "Đơn hàng của tôi": return new OrdersPanel();
            case "Hôm nay ăn gì?":   return new RecipePanel();
            case "Tài khoản":        return new AccountPanel(user);
            // admin tabs: Order management, Products, Vouchers, Users
            case "Quản lý đơn hàng": return new AdminOrderPanel();
            case "Sản phẩm":         return new AdminProductPanel();
            case "Mã giảm giá":      return new AdminVoucherPanel();
            case "Người dùng":       return new AdminUserPanel();
            // shipper tab: Orders to deliver
            case "Đơn cần giao":     return new ShipperPanel();
            default:                 return new JPanel();
        }
    }

    /** Reloads the data of the tab that is open now. */
    private void refreshSelectedTab() {
        Component c = tabs.getSelectedComponent();
        // instanceof + cast: only panels that implement Refreshable can be refreshed
        if (c instanceof Refreshable) {
            ((Refreshable) c).refresh();   // the panel's own refresh() runs
        }
    }

    /**
     * Opens the tab with this name (e.g. the cart after "Đặt hàng").
     * ShopPanel and CartPanel call this through the reference to the main window they keep.
     *
     * @param name the tab title, e.g. "Giỏ hàng" (Cart)
     */
    public void showTab(String name) {
        int i = tabs.indexOfTab(name);
        if (i >= 0) {
            tabs.setSelectedIndex(i);
        }
    }
}
