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

/** Admin: all products, add, edit, add stock, hide or show, low-stock list. */
public class AdminProductPanel extends JPanel implements Refreshable {

    private final AdminController adminController = new AdminController();
    private final ProductController productController = new ProductController();
    private final JTable table = UI.table("ID", "Sản phẩm", "Đơn vị", "Giá gốc", "Giá KM", "Tồn kho",
            "Mã giảm giá", "Trạng thái");
    private final JCheckBox lowStockBox = new JCheckBox("Chỉ hiện hàng sắp hết (≤ " + AdminController.LOW_STOCK + ")");
    private ArrayList<Product> products = new ArrayList<>();

    public AdminProductPanel() {
        super(new BorderLayout(0, 6));
        setBorder(UI.padding(10));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(UI.title("Sản phẩm"));
        top.add(new JLabel("    "));
        top.add(lowStockBox);
        lowStockBox.addActionListener(e -> refresh());

        UI.widths(table, 40, 260, 100, 90, 90, 70, 90, 90);
        UI.alignRight(table, 3, 4, 5);

        JButton add = UI.button("+ Thêm sản phẩm");
        JButton edit = UI.plainButton("Sửa");
        JButton stock = UI.plainButton("Nhập thêm hàng");
        JButton toggle = UI.plainButton("Ẩn / Hiện");
        add.addActionListener(e -> edit(null));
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

        add(top, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        try {
            products = lowStockBox.isSelected() ? adminController.getLowStockProducts() : adminController.getAllProducts();
        } catch (ShopException e) {
            UI.error(this, e);
            return;
        }
        UI.model(table).setRowCount(0);
        for (Product p : products) {
            UI.model(table).addRow(new Object[] {p.getProductId(), p.getName(), p.getUnit(), Format.money(p.getPrice()),
                    p.isOnSale() ? Format.money(p.getSalePrice()) : "", p.getStock(),
                    p.isVoucherEligible() ? "Áp dụng" : "Không", p.isActive() ? "Đang bán" : "Đã ẩn"});
        }
    }

    private Product selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một sản phẩm");
            return null;
        }
        return products.get(row);
    }

    private void addStock() {
        Product p = selected();
        if (p == null) {
            return;
        }
        String text = JOptionPane.showInputDialog(this, "Nhập thêm bao nhiêu " + p.getUnit() + " \"" + p.getName() + "\"?", "10");
        if (text == null) {
            return;
        }
        try {
            adminController.addStock(p, (int) UI.number(text, 0));
            refresh();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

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

    /** Form for a new product (p == null) or for changing p. */
    private void edit(Product p) {
        JComboBox<Category> categoryBox = new JComboBox<>();
        JTextField name = new JTextField(p == null ? "" : p.getName(), 24);
        JTextField unit = new JTextField(p == null ? "" : p.getUnit(), 24);
        JTextField price = new JTextField(p == null ? "" : String.valueOf(p.getPrice()), 24);
        JTextField salePrice = new JTextField(p == null || p.getSalePrice() == null ? "" : String.valueOf(p.getSalePrice()), 24);
        JTextField stock = new JTextField(p == null ? "0" : String.valueOf(p.getStock()), 24);
        JTextField origin = new JTextField(p == null ? "Việt Nam" : p.getOrigin(), 24);
        JTextField description = new JTextField(p == null || p.getDescription() == null ? "" : p.getDescription(), 24);
        JCheckBox voucher = new JCheckBox("Áp dụng mã giảm giá", p == null || p.isVoucherEligible());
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
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Danh mục", "Tên sản phẩm", "Đơn vị bán (vd. Khay 300g)", "Giá gốc (đ)",
                "Giá khuyến mãi (để trống = không)", "Tồn kho", "Xuất xứ", "Mô tả"};
        java.awt.Component[] fields = {categoryBox, name, unit, price, salePrice, stock, origin, description};
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]), UI.gbc(0, i));
            form.add(fields[i], UI.gbc(1, i));
        }
        form.add(voucher, UI.gbc(1, labels.length));
        String title = p == null ? "Thêm sản phẩm" : "Sửa sản phẩm";
        while (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Category c = (Category) categoryBox.getSelectedItem();
                long sale = UI.number(salePrice.getText(), 0);
                Product changed = new Product(p == null ? 0 : p.getProductId(), c.getCategoryId(), name.getText().trim(),
                        unit.getText().trim(), UI.number(price.getText(), 0), sale == 0 ? null : sale,
                        (int) UI.number(stock.getText(), 0), origin.getText().trim(),
                        description.getText().isBlank() ? null : description.getText().trim(),
                        voucher.isSelected(), p == null || p.isActive());
                adminController.saveProduct(changed);
                refresh();
                return;
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }
}
