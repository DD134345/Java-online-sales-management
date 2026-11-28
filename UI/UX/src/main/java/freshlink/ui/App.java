package freshlink.ui;

import freshlink.controller.SetupController;
import freshlink.controller.ShopException;

import javax.swing.SwingUtilities;

/** Starts FreshLink: checks the database, then opens the login window. */
public class App {

    public static void main(String[] args) {
        // Swing windows must be created on the event dispatching thread (Lecture 8)
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                UI.setup();
                start();
            }
        });
    }

    /** Opens the login window, or the database settings first if the database cannot be used. */
    public static void start() {
        SetupController setup = new SetupController();
        String error = setup.testConnection();
        boolean ready = false;
        if (error == null) {
            try {
                ready = setup.isDatabaseReady();
            } catch (ShopException e) {
                error = e.getMessage();
            }
        }
        if (error != null || !ready) {
            new DatabaseDialog(null, error).setVisible(true);   // modal: waits until it is closed
        }
        new LoginFrame().setVisible(true);
    }
}
