package freshlink.ui;

import freshlink.controller.SetupController;
import freshlink.controller.ShopException;

import javax.swing.SwingUtilities;

/**
 * Starts FreshLink: checks the database, then opens the login window.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. This class holds the
 * {@code main} method, so it is the entry point of the whole program (it is also the
 * Main-Class of FreshLink.jar, see UI/UX/pom.xml).</p>
 *
 * <p>Startup flow:</p>
 * <ol>
 *   <li>{@code main} asks Swing to run the start code on the event dispatch thread.</li>
 *   <li>{@link UI#setup()} chooses the font and the look and feel (colors) for all windows.</li>
 *   <li>{@link #start()} asks the Controller tier ({@code SetupController}) whether the
 *       database can be reached and whether the tables exist.</li>
 *   <li>If not, the {@link DatabaseDialog} opens first so the user can type the database
 *       password and create the sample data.</li>
 *   <li>Then the {@link LoginFrame} opens. After a successful login it opens the
 *       {@link MainFrame}, whose tabs depend on the role (customer, admin or shipper).</li>
 * </ol>
 *
 * <p>Concepts shown: anonymous inner class (the {@code Runnable}), the Swing event dispatch
 * thread, modal dialogs, exception handling with the project's own {@code ShopException}.</p>
 */
public class App {

    /**
     * Program entry point.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        // Swing windows must be created on the event dispatching thread (Lecture 8)
        // invokeLater puts the Runnable in the queue of that thread; Swing runs it soon after.
        // new Runnable() { ... } is an anonymous inner class that implements the Runnable interface.
        SwingUtilities.invokeLater(new Runnable() {
            /** The only method of Runnable: Swing calls it on the event dispatching thread. */
            @Override
            public void run() {
                // 1. same font and colors for every window
                UI.setup();
                // 2. check the database, then show the login window
                start();
            }
        });
    }

    /** Opens the login window, or the database settings first if the database cannot be used. */
    public static void start() {
        // Controller call: SetupController is the only class that knows how to check the database.
        // The UI never opens a database connection itself (3-tier rule).
        SetupController setup = new SetupController();
        // testConnection() returns null when the connection works, otherwise the error text
        String error = setup.testConnection();
        boolean ready = false;
        if (error == null) {
            // The connection works: now check that the FreshLink tables already exist
            try {
                ready = setup.isDatabaseReady();
            } catch (ShopException e) {
                // ShopException = an error message prepared by the Controller tier for the user
                error = e.getMessage();
            }
        }
        // Database not reachable or tables missing: show the database settings window first
        if (error != null || !ready) {
            new DatabaseDialog(null, error).setVisible(true);   // modal: waits until it is closed
        }
        // Finally open the login window
        new LoginFrame().setVisible(true);
    }
}
