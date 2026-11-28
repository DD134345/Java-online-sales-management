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

/** Colors, fonts and small helpers so every screen looks the same. */
public class UI {

    public static final Color GREEN = new Color(0x0A8F3C);
    public static final Color DARK_GREEN = new Color(0x066B2C);
    public static final Color LIGHT_GREEN = new Color(0xE8F5EC);
    public static final Color BACKGROUND = new Color(0xF6F8F7);
    public static final Color ORANGE = new Color(0xE8590C);
    public static final Color RED = new Color(0xD32F2F);
    public static final Color GREY = new Color(0x6B7280);

    public static String fontName = "SansSerif";

    private UI() {
    }

    /** Chooses a font that has Vietnamese letters and sets the look and feel of Swing. */
    public static void setup() {
        String[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String f : new String[] {"Segoe UI", "Arial", "DejaVu Sans"}) {
            if (Arrays.asList(fonts).contains(f)) {
                fontName = f;
                break;
            }
        }
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // keep the default look and feel
        }
        UIManager.put("nimbusBase", DARK_GREEN);
        UIManager.put("nimbusFocus", GREEN);
        UIManager.put("nimbusSelectionBackground", GREEN);
        UIManager.put("control", BACKGROUND);
        UIManager.put("Table.alternateRowColor", new Color(0xF2F7F3));
        Font normal = font(Font.PLAIN, 14);
        for (String key : new String[] {"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "List.font", "TextArea.font", "TabbedPane.font",
                "RadioButton.font", "CheckBox.font", "Spinner.font", "OptionPane.messageFont",
                "OptionPane.buttonFont", "ToolTip.font", "TitledBorder.font"}) {
            UIManager.put(key, normal);
        }
    }

    public static Font font(int style, int size) {
        return new Font(fontName, style, size);
    }

    /** A green button (primary action). */
    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(GREEN);
        b.setForeground(Color.WHITE);
        b.setFont(font(Font.BOLD, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** A normal (secondary) button. */
    public static JButton plainButton(String text) {
        JButton b = new JButton(text);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 20));
        l.setForeground(DARK_GREEN);
        return l;
    }

    public static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 14));
        return l;
    }

    public static Border padding(int size) {
        return BorderFactory.createEmptyBorder(size, size, size, size);
    }

    public static Border titled(String title) {
        return BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xCFE3D5)), title), padding(6));
    }

    /** A white panel with a little space around its content. */
    public static JPanel card(JPanel panel) {
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xDDE7E0)), padding(10)));
        return panel;
    }

    /** A table whose cells cannot be edited; one row can be selected. */
    public static JTable table(String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(model);
        t.setRowHeight(28);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(font(Font.BOLD, 14));
        t.getTableHeader().setReorderingAllowed(false);
        t.setFillsViewportHeight(true);
        return t;
    }

    public static DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    /** Right-aligns the money columns of a table. */
    public static void alignRight(JTable t, int... columns) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(JLabel.RIGHT);
        for (int c : columns) {
            t.getColumnModel().getColumn(c).setCellRenderer(r);
        }
    }

    /** Sets the preferred widths of the columns. */
    public static void widths(JTable t, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Colors a column orange (sale prices, discounts). */
    public static void highlight(JTable t, int column) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
                if (!selected) {
                    c.setForeground(ORANGE);
                }
                setFont(font(Font.BOLD, 14));
                setHorizontalAlignment(JLabel.RIGHT);
                return c;
            }
        };
        t.getColumnModel().getColumn(column).setCellRenderer(r);
    }

    public static GridBagConstraints gbc(int x, int y) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    public static void error(Component parent, ShopException e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "FreshLink", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "FreshLink", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "FreshLink", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    /** Reads a whole number from a text box; empty = the default value. */
    public static long number(String text, long defaultValue) throws ShopException {
        String t = text.trim().replace(".", "").replace(",", "");
        if (t.isEmpty()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(t);   // type wrapper (Lecture 6)
        } catch (NumberFormatException e) {
            throw new ShopException("\"" + text + "\" không phải là số");
        }
    }
}
