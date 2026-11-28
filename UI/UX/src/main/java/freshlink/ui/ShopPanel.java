package freshlink.ui;

import freshlink.controller.CartController;
import freshlink.controller.Format;
import freshlink.controller.ProductController;
import freshlink.controller.ShopException;
import freshlink.database.model.Category;
import freshlink.database.model.Product;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

/** The shop: category menu, search with price filter, product table, "add to cart". */
public class ShopPanel extends JPanel implements Refreshable {

    private static final String HOT_DEALS = "Khuyến mãi hot";

    private final ProductController productController = new ProductController();
    private final CartController cartController = new CartController();
    private final MainFrame frame;

    private final DefaultListModel<Object> categoryModel = new DefaultListModel<>();
    private final JList<Object> categoryList = new JList<>(categoryModel);
    private final JTextField keywordField = new JTextField(18);
    private final JTextField minField = new JTextField(7);
    private final JTextField maxField = new JTextField(7);
    private final JTable table = UI.table("Sản phẩm", "Đơn vị", "Giá gốc", "Giá bán", "Giảm", "Xuất xứ", "Còn");
    private final JLabel titleLabel = UI.title(HOT_DEALS);
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private ArrayList<Product> shown = new ArrayList<>();

    public ShopPanel(MainFrame frame) {
        super(new BorderLayout());
        this.frame = frame;
        setBorder(UI.padding(10));

        // left: categories
        categoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryList.setFixedCellHeight(30);
        categoryList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedCategory();
            }
        });

        // top: search bar
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new JLabel("Tìm:"));
        searchBar.add(keywordField);
        searchBar.add(new JLabel("Giá từ"));
        searchBar.add(minField);
        searchBar.add(new JLabel("đến"));
        searchBar.add(maxField);
        JButton searchButton = UI.button("Tìm kiếm");
        searchButton.addActionListener(e -> search());
        keywordField.addActionListener(e -> search());
        searchBar.add(searchButton);

        // center: products
        UI.widths(table, 260, 110, 90, 90, 60, 110, 60);
        UI.alignRight(table, 2, 4, 6);
        UI.highlight(table, 3);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetails();
                }
            }
        });

        // bottom: actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton detailsButton = UI.plainButton("Xem chi tiết & đánh giá");
        JButton addButton = UI.button("Thêm vào giỏ");
        detailsButton.addActionListener(e -> showDetails());
        addButton.addActionListener(e -> addToCart());
        actions.add(new JLabel("Số lượng:"));
        actions.add(quantitySpinner);
        actions.add(detailsButton);
        actions.add(addButton);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(searchBar, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(0, 6));
        list.add(titleLabel, BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, UI.scroll(categoryList), center);
        split.setDividerLocation(250);
        add(split, BorderLayout.CENTER);
        loadCategories();
    }

    private void loadCategories() {
        try {
            categoryModel.clear();
            categoryModel.addElement(HOT_DEALS);
            for (Category c : productController.getCategories()) {
                categoryModel.addElement(c);
            }
            categoryList.setSelectedIndex(0);
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    @Override
    public void refresh() {
        showSelectedCategory();   // stock and prices may have changed
    }

    private void showSelectedCategory() {
        Object selected = categoryList.getSelectedValue();
        try {
            if (selected instanceof Category) {
                Category c = (Category) selected;
                titleLabel.setText(c.getName());
                show(productController.getProducts(c));
            } else {
                titleLabel.setText(HOT_DEALS);
                show(productController.getHotDeals());
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void search() {
        try {
            long min = UI.number(minField.getText(), 0);
            long max = UI.number(maxField.getText(), Long.MAX_VALUE);
            Object selected = categoryList.getSelectedValue();
            Category category = (selected instanceof Category) ? (Category) selected : null;
            show(productController.search(keywordField.getText(), category, min, max));
            titleLabel.setText("Kết quả tìm kiếm" + (category == null ? "" : " trong " + category.getName()));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void show(ArrayList<Product> products) {
        shown = products;
        UI.model(table).setRowCount(0);
        for (Product p : products) {
            UI.model(table).addRow(new Object[] {
                    p.getName(), p.getUnit(),
                    p.isOnSale() ? Format.money(p.getPrice()) : "",
                    Format.money(p.getFinalPrice()),
                    p.isOnSale() ? "-" + p.getDiscountPercent() + "%" : "",
                    p.getOrigin(),
                    p.isInStock() ? String.valueOf(p.getStock()) : "Hết hàng"});
        }
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Hãy chọn một sản phẩm trong bảng");
            return null;
        }
        return shown.get(row);
    }

    private void addToCart() {
        Product p = selectedProduct();
        if (p == null) {
            return;
        }
        int quantity = (Integer) quantitySpinner.getValue();
        try {
            cartController.add(p, quantity);
            UI.info(this, "Đã thêm " + quantity + " x " + p.getName() + " vào giỏ hàng");
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void showDetails() {
        Product p = selectedProduct();
        if (p != null) {
            new ProductDialog(frame, p).setVisible(true);
        }
    }
}
