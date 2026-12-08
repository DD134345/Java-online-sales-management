package freshlink.ui;

import freshlink.controller.ShopException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.Arrays;

/**
 * Colors, fonts and small helpers so every screen looks the same.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. It is a utility class:
 * only static constants and static methods, and a private constructor so nobody can create
 * an object of it. The other screens call e.g. {@code UI.button("...")} or {@code UI.table(...)}
 * instead of repeating the same Swing code in every file (code reuse).</p>
 *
 * <p>Role in the startup flow: {@link App} calls {@link #setup()} first, before any window is
 * created, so the font and the Nimbus look and feel apply to all windows (database check ->
 * DatabaseDialog -> LoginFrame -> MainFrame by role).</p>
 *
 * <p>Concepts shown: static members, constants ({@code static final}), varargs parameters
 * ({@code String... columns}), anonymous inner classes that override a method
 * ({@code isCellEditable}, {@code getTableCellRendererComponent}), JTable with a
 * DefaultTableModel, JOptionPane message dialogs, and converting text to a number with a
 * wrapper class.</p>
 */
public class UI {

    // ---- Colors of FreshLink (green like a fresh-food market; orange for prices on sale) ----
    /** Main green: primary buttons, selection. */
    public static final Color GREEN = new Color(0x0A8F3C);
    /** Dark green: titles. */
    public static final Color DARK_GREEN = new Color(0x066B2C);
    /** Very light green: backgrounds of highlighted areas. */
    public static final Color LIGHT_GREEN = new Color(0xE8F5EC);
    /** Light grey-green background of all windows. */
    public static final Color BACKGROUND = new Color(0xF6F8F7);
    /** Orange: sale prices and discounts. */
    public static final Color ORANGE = new Color(0xE8590C);
    /** Red: errors and warnings. */
    public static final Color RED = new Color(0xD32F2F);
    /** Grey: hints and less important text. */
    public static final Color GREY = new Color(0x6B7280);

    /** Name of the font used everywhere; setup() replaces it with a font that has Vietnamese letters. */
    public static String fontName = "SansSerif";

    /** Private constructor: UI only has static helpers, so no object is ever needed. */
    private UI() {
    }

    /** Chooses a font that has Vietnamese letters and sets the look and feel of Swing. */
    public static void setup() {
        // Ask the operating system which fonts are installed
        String[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        // Take the first of these fonts that exists (Segoe UI on Windows, DejaVu Sans on Linux)
        for (String f : new String[] {"Segoe UI", "Arial", "DejaVu Sans"}) {
            if (Arrays.asList(fonts).contains(f)) {
                fontName = f;
                break;
            }
        }
        // Nimbus is a modern look and feel that comes with Java
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // keep the default look and feel
        }
        // Change the Nimbus colors to the FreshLink greens
        UIManager.put("nimbusBase", DARK_GREEN);
        UIManager.put("nimbusFocus", GREEN);
        UIManager.put("nimbusSelectionBackground", GREEN);
        UIManager.put("control", BACKGROUND);
        UIManager.put("Table.alternateRowColor", new Color(0xF2F7F3));
        // Use the chosen font (size 14) for every kind of Swing component
        Font normal = font(Font.PLAIN, 14);
        for (String key : new String[] {"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "List.font", "TextArea.font", "TabbedPane.font",
                "RadioButton.font", "CheckBox.font", "Spinner.font", "OptionPane.messageFont",
                "OptionPane.buttonFont", "ToolTip.font", "TitledBorder.font"}) {
            UIManager.put(key, normal);
        }
    }

    /**
     * The FreshLink font in a given style and size.
     *
     * @param style Font.PLAIN, Font.BOLD or Font.ITALIC
     * @param size  size in points
     * @return the font
     */
    public static Font font(int style, int size) {
        return new Font(fontName, style, size);
    }

    /**
     * A green button (primary action).
     *
     * @param text the text on the button
     * @return the new button
     */
    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(GREEN);
        b.setForeground(Color.WHITE);
        b.setFont(font(Font.BOLD, 14));
        // the mouse pointer becomes a hand over the button
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /**
     * A normal (secondary) button.
     *
     * @param text the text on the button
     * @return the new button
     */
    public static JButton plainButton(String text) {
        JButton b = new JButton(text);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /**
     * A big dark-green label used as the title of a screen.
     *
     * @param text the title
     * @return the new label
     */
    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 20));
        l.setForeground(DARK_GREEN);
        return l;
    }

    /**
     * A label in bold.
     *
     * @param text the text
     * @return the new label
     */
    public static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 14));
        return l;
    }

    /**
     * An empty border: free space of the same size on all four sides.
     *
     * @param size the space in pixels
     * @return the border
     */
    public static Border padding(int size) {
        return BorderFactory.createEmptyBorder(size, size, size, size);
    }

    /**
     * A thin green frame with a title in its top line (used to group fields of a form).
     *
     * @param title the text shown in the frame
     * @return the border
     */
    public static Border titled(String title) {
        return BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xCFE3D5)), title), padding(6));
    }

    /**
     * A white panel with a little space around its content.
     *
     * @param panel the panel to style
     * @return the same panel (so the call can be written inside another expression)
     */
    public static JPanel card(JPanel panel) {
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xDDE7E0)), padding(10)));
        return panel;
    }

    /**
     * A table whose cells cannot be edited; one row can be selected.
     *
     * @param columns the column titles (varargs: any number of strings)
     * @return the new table; its data is held in a DefaultTableModel, see {@link #model(JTable)}
     */
    public static JTable table(String... columns) {
        // MVC inside Swing: the table model holds the data, the JTable only draws it.
        // Anonymous subclass of DefaultTableModel that overrides isCellEditable(),
        // so the user can read the table but not type into it.
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            /**
             * Asked by the JTable before a cell is edited.
             *
             * @param row    row of the cell
             * @param column column of the cell
             * @return always false: no cell can be edited, the tables are read-only
             */
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(model);
        t.setRowHeight(28);
        // only one row can be selected at a time
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(font(Font.BOLD, 14));
        // the user cannot drag the columns into another order
        t.getTableHeader().setReorderingAllowed(false);
        t.setFillsViewportHeight(true);
        return t;
    }

    /**
     * The data model of a table made by {@link #table(String...)}.
     * The screens use it to clear the rows (setRowCount(0)) and add new rows (addRow).
     *
     * @param t the table
     * @return its model, cast to DefaultTableModel
     */
    public static DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    /**
     * Puts a component (usually a table) into a scroll pane with a white background.
     *
     * @param c the component
     * @return the scroll pane
     */
    public static JScrollPane scroll(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    /**
     * Right-aligns the money columns of a table.
     *
     * @param t       the table
     * @param columns indexes of the columns to align (0 = first column)
     */
    public static void alignRight(JTable t, int... columns) {
        // A cell renderer decides how a cell is drawn; this one draws text on the right side
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(JLabel.RIGHT);
        for (int c : columns) {
            t.getColumnModel().getColumn(c).setCellRenderer(r);
        }
    }

    /**
     * Sets the preferred widths of the columns.
     *
     * @param t      the table
     * @param widths one width in pixels per column, from the first column on
     */
    public static void widths(JTable t, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /**
     * Colors a column orange (sale prices, discounts).
     *
     * @param t      the table
     * @param column index of the column
     */
    public static void highlight(JTable t, int column) {
        // Anonymous subclass of DefaultTableCellRenderer: it overrides the method that
        // Swing calls for every cell, and changes the color, font and alignment
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            /**
             * Called by Swing for every cell of the column before it is drawn.
             *
             * @param table    the table
             * @param value    the value of the cell
             * @param selected true if the row is selected
             * @param focus    true if the cell has the keyboard focus
             * @param row      row of the cell
             * @param col      column of the cell
             * @return the component that draws the cell (orange, bold, right-aligned)
             */
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                // let the parent class do the normal drawing first, then change it
                Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
                if (!selected) {
                    // keep the normal selection color when the row is selected
                    c.setForeground(ORANGE);
                }
                setFont(font(Font.BOLD, 14));
                setHorizontalAlignment(JLabel.RIGHT);
                return c;
            }
        };
        t.getColumnModel().getColumn(column).setCellRenderer(r);
    }

    /**
     * Position of a component in a GridBagLayout (a form with rows and columns).
     *
     * @param x column (0 = left)
     * @param y row (0 = top)
     * @return the constraints with 5 pixels of space around, aligned left, stretched horizontally
     */
    public static GridBagConstraints gbc(int x, int y) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    /**
     * Shows the message of a ShopException in a warning box.
     * Every screen catches ShopException from the Controller tier and calls this method,
     * so the user sees a clear message (e.g. "out of stock") instead of a crash.
     *
     * @param parent the window the box is centered on
     * @param e      the exception thrown by the Controller tier
     */
    public static void error(Component parent, ShopException e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "FreshLink", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Shows an information message (e.g. "order placed").
     *
     * @param parent  the window the box is centered on
     * @param message the text
     */
    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "FreshLink", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Asks a Yes/No question (e.g. before cancelling an order).
     *
     * @param parent  the window the box is centered on
     * @param message the question
     * @return true if the user pressed Yes
     */
    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "FreshLink", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    /**
     * Shows a form (a panel of labels and text boxes) in a modal OK / Cancel dialog.
     * The screens call it in a loop, so the form opens again after an error and the user can fix it:
     * {@code while (UI.showForm(this, form, "...")) { try { save; return; } catch (ShopException e) { ... } }}
     *
     * @param parent the window the dialog is centered on
     * @param form   the panel with the input fields
     * @param title  the title of the dialog
     * @return true if the user pressed OK, false for Cancel or closing the dialog
     */
    public static boolean showForm(Component parent, JComponent form, String title) {
        return JOptionPane.showConfirmDialog(parent, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /**
     * Reads a whole number from a text box; empty = the default value.
     * Dots and commas are removed first, so "50.000" and "50,000" both give 50000.
     *
     * @param text         what the user typed
     * @param defaultValue the value used when the box is empty
     * @return the number
     * @throws ShopException if the text is not a number (the message is shown to the user)
     */
    public static long number(String text, long defaultValue) throws ShopException {
        String t = text.trim().replace(".", "").replace(",", "");
        if (t.isEmpty()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(t);   // type wrapper (Lecture 6)
        } catch (NumberFormatException e) {
            // "... không phải là số" = "... is not a number"
            throw new ShopException("\"" + text + "\" không phải là số");
        }
    }
}
