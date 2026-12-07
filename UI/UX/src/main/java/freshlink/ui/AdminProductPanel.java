package freshlink.ui;

import freshlink.controller.AdminController;
import freshlink.controller.Format;
import freshlink.controller.ProductController;
import freshlink.controller.ShopException;
import freshlink.database.model.Category;
import freshlink.database.model.Product;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;

/**
 * Admin: all products, add, edit, add stock, hide or show, low-stock list.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. The tab "Sản phẩm" ("Products") of the
 * admin main window. It calls AdminController (admin-only actions and product validation) and
 * ProductController (the category list for the form).
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - one form method edit(p) used for both "add" (p == null) and "edit" (p != null);
 * - JComboBox of Category objects, JCheckBox, JOptionPane input and confirm dialogs;
 * - immutable-style update: a NEW Product object is built from the form and sent to the Controller.
 */
public class AdminProductPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();       // admin actions
    private final ProductController productController = new ProductController(); // categories
    // columns: ID, product, unit, original price, sale price ("Giá KM"), stock, voucher?, status
    private final JTable table = UI.table("ID", "Sản phẩm", "Đơn vị", "Giá gốc", "Giá KM", "Tồn kho",
            "Mã giảm giá", "Trạng thái");
    // filter: "only show products that are almost sold out (≤ 10)"
    private final JCheckBox lowStockBox = new JCheckBox("Chỉ hiện hàng sắp hết (≤ " + AdminController.LOW_STOCK + ")");
    // row i of the table = products.get(i)
    private ArrayList<Product> products = new ArrayList<>();

    /** Builds the screen: title + filter on top, product table, action buttons at the bottom. */
    public AdminProductPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        // ---- top: title "Sản phẩm" (Products) and the low-stock filter ----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Sản phẩm"));
        top.add(new JLabel("    "));   // empty space
        top.add(lowStockBox);
        // ticking / unticking the box reloads the table
        lowStockBox.addActionListener(e -> refresh());

        // column widths; prices and stock right-aligned
        UI.widths(table, 40, 260, 100, 90, 90, 70, 90, 90);
        UI.alignRight(table, 3, 4, 5);

        // ---- buttons: add product, edit ("Sửa"), receive stock ("Nhập thêm hàng"), hide / show ("Ẩn / Hiện") ----
        JButton add = UI.button("+ Thêm sản phẩm");
        JButton edit = UI.plainButton("Sửa");
        JButton stock = UI.plainButton("Nhập thêm hàng");
        JButton toggle = UI.plainButton("Ẩn / Hiện");
        // add = the form with no product (null)
        add.addActionListener(e -> edit(null));
        // edit = the form filled with the selected product
        edit.addActionListener(e -> {
            Product p = selected();
            if (p != null) {
                edit(p);
            }
        });
        stock.addActionListener(e -> addStock());
        toggle.addActionListener(e -> toggle());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(toggle);
        buttons.add(stock);
        buttons.add(edit);
        buttons.add(add);

        // place the parts in the BorderLayout
        add(top, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** From Refreshable: loads all products, or only the low-stock ones when the box is ticked. */
    @Override
    public void refresh() {
        try {
            products = lowStockBox.isSelected() ? adminController.getLowStockProducts() : adminController.getAllProducts();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // rebuild the table; sale price empty when not on sale;
        // "Áp dụng"/"Không" = voucher applies / does not; "Đang bán"/"Đã ẩn" = on sale in the shop / hidden
        UI.model(table).setRowCount(0);
        for (Product p : products) {
            UI.model(table).addRow(new Object[] {p.getProductId(), p.getName(), p.getUnit(), Format.money(p.getPrice()),
                    p.isOnSale() ? Format.money(p.getSalePrice()) : "", p.getStock(),
                    p.isVoucherEligible() ? "Áp dụng" : "Không", p.isActive() ? "Đang bán" : "Đã ẩn"});
        }
    }

    /**
     * The product of the selected row; shows "please select a product" if none.
     *
     * @return the selected product, or null
     */
    private Product selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một sản phẩm");
            return null;
        }
        return products.get(row);
    }

    /** "Nhập thêm hàng": asks how many units arrived and adds them to the stock. */
    private void addStock() {
        Product p = selected();
        if (p == null) {
            return;
        }
        // input dialog: "how many <unit> of <name> to add?", suggested value 10
        String text = JOptionPane.showInputDialog(this, "Nhập thêm bao nhiêu " + p.getUnit() + " \"" + p.getName() + "\"?", "10");
        // null = Cancel
        if (text == null) {
            return;
        }
        try {
            // UI.number turns the text into a number (or throws "... is not a number")
            adminController.addStock(p, (int) UI.number(text, 0));
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** "Ẩn / Hiện": hides the selected product from the shop, or shows it again. */
    private void toggle() {
        Product p = selected();
        if (p == null) {
            return;
        }
        try {
            adminController.toggleProduct(p);
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /**
     * Form for a new product (p == null) or for changing p.
     *
     * @param p the product to edit, or null to add a new one
     */
    private void edit(Product p) {
        // ---- the input fields; for an edit they are filled with the current values ----
        JComboBox<Category> categoryBox = new JComboBox<>();
        JTextField name = new JTextField(p == null ? "" : p.getName(), 24);
        JTextField unit = new JTextField(p == null ? "" : p.getUnit(), 24);
        JTextField price = new JTextField(p == null ? "" : String.valueOf(p.getPrice()), 24);
        JTextField salePrice = new JTextField(p == null || p.getSalePrice() == null ? "" : String.valueOf(p.getSalePrice()), 24);
        JTextField stock = new JTextField(p == null ? "0" : String.valueOf(p.getStock()), 24);
        JTextField origin = new JTextField(p == null ? "Việt Nam" : p.getOrigin(), 24);
        JTextField description = new JTextField(p == null || p.getDescription() == null ? "" : p.getDescription(), 24);
        // "Áp dụng mã giảm giá" = vouchers apply (ticked for a new product)
        JCheckBox voucher = new JCheckBox("Áp dụng mã giảm giá", p == null || p.isVoucherEligible());
        // fill the category combo box with the sub-categories and select the product's category
        try {
            for (Category c : productController.getCategories()) {
                if (!c.isMainCategory()) {   // products belong to sub-categories
                    categoryBox.addItem(c);
                    if (p != null && c.getCategoryId() == p.getCategoryId()) {
                        categoryBox.setSelectedItem(c);
                    }
                }
            }
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        // ---- the form: labels in column 0, fields in column 1 (GridBagLayout) ----
        // labels: category, product name, selling unit (e.g. tray 300 g), original price, sale price
        // (empty = none), stock, origin, description
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Danh mục", "Tên sản phẩm", "Đơn vị bán (vd. Khay 300g)", "Giá gốc (đ)",
                "Giá khuyến mãi (để trống = không)", "Tồn kho", "Xuất xứ", "Mô tả"};
        java.awt.Component[] fields = {categoryBox, name, unit, price, salePrice, stock, origin, description};
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i));
            form.add(fields[i], UI.gbc(1, i));
        }
        form.add(voucher, UI.gbc(1, labels.length));
        // dialog title: "Thêm sản phẩm" (add product) or "Sửa sản phẩm" (edit product)
        String title = p == null ? "Thêm sản phẩm" : "Sửa sản phẩm";
        // OK / Cancel; after an error the form is shown again with the typed values
        while (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Category c = (Category) categoryBox.getSelectedItem();
                // empty sale price -> 0 -> null (not on sale)
                long sale = UI.number(salePrice.getText(), 0);
                // build a Product from the form: id 0 for a new product, the old id for an edit;
                // empty description -> null; a new product is active, an edited one keeps its state
                Product changed = new Product(p == null ? 0 : p.getProductId(), c.getCategoryId(), name.getText().trim(),
                        unit.getText().trim(), UI.number(price.getText(), 0), sale == 0 ? null : sale,
                        (int) UI.number(stock.getText(), 0), origin.getText().trim(),
                        description.getText().isBlank() ? null : description.getText().trim(),
                        voucher.isSelected(), p == null || p.isActive());
                // the Controller validates (name, unit, price, sale price) and inserts or updates
                adminController.saveProduct(changed);
                refresh();
                return;
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }
}
