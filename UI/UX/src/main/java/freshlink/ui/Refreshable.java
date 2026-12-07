package freshlink.ui;

/**
 * A screen that reloads its data from the Controller each time its tab is opened.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design.</p>
 *
 * <p>OOP concept: this is an interface. Every tab panel of the main window (ShopPanel,
 * CartPanel, OrdersPanel, AdminOrderPanel, ...) implements it. {@link MainFrame} only knows
 * that the selected tab is "a Refreshable" and calls {@code refresh()} on it; Java then runs the
 * {@code refresh()} of the real class (polymorphism / dynamic method dispatch).
 * So the main window does not need one if-statement per screen.</p>
 */
public interface Refreshable {

    /** Reads the newest data from the Controller tier and shows it again on the screen. */
    void refresh();
}
