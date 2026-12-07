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

/**
 * The shop: category menu, search with price filter, product table, "add to cart".
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. This is the customer tab
 * "Cửa hàng" (Shop). On the left is a list of categories; the first entry "Khuyến mãi hot"
 * (Hot deals) shows the products on sale. On the right: a search bar (keyword, price from / to),
 * the product table, a quantity box and the buttons "Xem chi tiết &amp; đánh giá" (Details and
 * reviews) and "Thêm vào giỏ" (Add to cart). Double-clicking a row also opens the details.</p>
 *
 * <p>Controllers used: {@code ProductController} (categories, products, hot deals, search) and
 * {@code CartController} (add to cart). Prices are formatted with the Controller's
 * {@code Format.money(...)}.</p>
 *
 * <p>Concepts shown: inheritance ({@code extends JPanel}), interface {@link Refreshable}
 * (polymorphism: MainFrame calls refresh() when the tab is opened), JList with a
 * DefaultListModel, JTable, JSplitPane, JSpinner, lambda listeners, an anonymous subclass of
 * MouseAdapter, {@code instanceof} and casting, ArrayList.</p>
 */
public class ShopPanel extends JPanel implements Refreshable {

    /** First entry of the category list: "Khuyến mãi hot" = "Hot deals" (products on sale). */
    private static final String HOT_DEALS = "Khuyến mãi hot";

    /** Controller for categories, products and search. */
    private final ProductController productController = new ProductController();
    /** Controller for the cart. */
    private final CartController cartController = new CartController();
    /** The main window (owner of the product details dialog). */
    private final MainFrame frame;

    /** Data of the category list. Holds the String HOT_DEALS and Category objects, so its type is Object. */
    private final DefaultListModel<Object> categoryModel = new DefaultListModel<>();
    /** The category menu on the left. */
    private final JList<Object> categoryList = new JList<>(categoryModel);
    /** Search keyword box. */
    private final JTextField keywordField = new JTextField(18);
    /** Minimum price box (empty = 0). */
    private final JTextField minField = new JTextField(7);
    /** Maximum price box (empty = no maximum). */
    private final JTextField maxField = new JTextField(7);
    /**
     * Product table. Columns: Product, Unit, Original price, Selling price, Discount, Origin, In stock.
     */
    private final JTable table = UI.table("Sản phẩm", "Đơn vị", "Giá gốc", "Giá bán", "Giảm", "Xuất xứ", "Còn");
    /** Title above the table: the category name, "Hot deals" or "Search results". */
    private final JLabel titleLabel = UI.title(HOT_DEALS);
    /** How many to add to the cart (1 to 99). */
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    /** The products shown in the table now; row i of the table = shown.get(i). */
    private ArrayList<Product> shown = new ArrayList<>();

    /**
     * Builds the shop tab.
     *
     * @param frame the main window
     */
    public ShopPanel(MainFrame frame) {
        super(new BorderLayout());
        this.frame = frame;
        setBorder(UI.padding(10));

        // left: categories
        categoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryList.setFixedCellHeight(30);
        // when the user clicks a category, its products are shown.
        // getValueIsAdjusting() is true while the mouse button is still down, so we wait for the end.
        categoryList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedCategory();
            }
        });

        // top: search bar
        // "Tìm" = "Search", "Giá từ ... đến" = "Price from ... to"
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new JLabel("Tìm:"));
        searchBar.add(keywordField);
        searchBar.add(new JLabel("Giá từ"));
        searchBar.add(minField);
        searchBar.add(new JLabel("đến"));
        searchBar.add(maxField);
        // "Tìm kiếm" = "Search" button; Enter in the keyword box also searches
        JButton searchButton = UI.button("Tìm kiếm");
        searchButton.addActionListener(e -> search());
        keywordField.addActionListener(e -> search());
        searchBar.add(searchButton);

        // center: products
        UI.widths(table, 260, 110, 90, 90, 60, 110, 60);
        // money and number columns on the right, the selling price in orange
        UI.alignRight(table, 2, 4, 6);
        UI.highlight(table, 3);
        // Anonymous subclass of MouseAdapter: only mouseClicked() is overridden.
        // A double click on a row opens the product details.
        table.addMouseListener(new MouseAdapter() {
            /**
             * Called by Swing after every mouse click on the table.
             *
             * @param e the click; getClickCount() is 2 for a double click
             */
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetails();
                }
            }
        });

        // bottom: actions
        // "Xem chi tiết & đánh giá" = "Details & reviews", "Thêm vào giỏ" = "Add to cart",
        // "Số lượng" = "Quantity"
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton detailsButton = UI.plainButton("Xem chi tiết & đánh giá");
        JButton addButton = UI.button("Thêm vào giỏ");
        detailsButton.addActionListener(e -> showDetails());
        addButton.addActionListener(e -> addToCart());
        actions.add(new JLabel("Số lượng:"));
        actions.add(quantitySpinner);
        actions.add(detailsButton);
        actions.add(addButton);

        // Right part: search bar (top), title + table (middle), actions (bottom)
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(searchBar, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(0, 6));
        list.add(titleLabel, BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);

        // JSplitPane: category list on the left, everything else on the right, with a movable divider
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, UI.scroll(categoryList), center);
        split.setDividerLocation(250);
        add(split, BorderLayout.CENTER);
        loadCategories();
    }

    /** Fills the category menu: "Hot deals" first, then the categories from the Controller. */
    private void loadCategories() {
        try {
            categoryModel.clear();
            categoryModel.addElement(HOT_DEALS);
            // Controller call: all categories (the JList shows each one with its toString())
            for (Category c : productController.getCategories()) {
                categoryModel.addElement(c);
            }
            // select "Hot deals" so the table is not empty at the start
            categoryList.setSelectedIndex(0);
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** Called by MainFrame each time the tab is opened (Refreshable). */
    @Override
    public void refresh() {
        showSelectedCategory();   // stock and prices may have changed
    }

    /** Shows the products of the selected category, or the hot deals. */
    private void showSelectedCategory() {
        Object selected = categoryList.getSelectedValue();
        try {
            // The list holds two kinds of objects: instanceof tells which one was clicked
            if (selected instanceof Category) {
                Category c = (Category) selected;
                titleLabel.setText(c.getName());
                // Controller call: active products of this category
                show(productController.getProducts(c));
            } else {
                titleLabel.setText(HOT_DEALS);
                // Controller call: products that are on sale now
                show(productController.getHotDeals());
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** Searches with the keyword and price range, inside the selected category (if one is selected). */
    private void search() {
        try {
            // empty price boxes: from 0 to "no limit"; UI.number throws ShopException if it is not a number
            long min = UI.number(minField.getText(), 0);
            long max = UI.number(maxField.getText(), Long.MAX_VALUE);
            Object selected = categoryList.getSelectedValue();
            // conditional operator: the category, or null = search in all categories
            Category category = (selected instanceof Category) ? (Category) selected : null;
            // Controller call: the search itself (the SQL is in the Database tier)
            show(productController.search(keywordField.getText(), category, min, max));
            // "Kết quả tìm kiếm (trong ...)" = "Search results (in ...)"
            titleLabel.setText("Kết quả tìm kiếm" + (category == null ? "" : " trong " + category.getName()));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /**
     * Puts a list of products into the table.
     *
     * @param products the products to show
     */
    private void show(ArrayList<Product> products) {
        // remember the list so a selected row can be turned back into its Product
        shown = products;
        // table refresh: remove all old rows, then add one row per product
        UI.model(table).setRowCount(0);
        for (Product p : products) {
            UI.model(table).addRow(new Object[] {
                    p.getName(), p.getUnit(),
                    // original price only when the product is on sale (it is shown next to the sale price)
                    p.isOnSale() ? Format.money(p.getPrice()) : "",
                    Format.money(p.getFinalPrice()),
                    p.isOnSale() ? "-" + p.getDiscountPercent() + "%" : "",
                    p.getOrigin(),
                    // "Hết hàng" = "Out of stock"
                    p.isInStock() ? String.valueOf(p.getStock()) : "Hết hàng"});
        }
    }

    /**
     * The product of the selected table row.
     *
     * @return the product, or null (after a message) if no row is selected
     */
    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row < 0) {
            // "Please choose a product in the table"
            UI.info(this, "Hãy chọn một sản phẩm trong bảng");
            return null;
        }
        return shown.get(row);
    }

    /** "Add to cart": adds the selected product with the chosen quantity. */
    private void addToCart() {
        Product p = selectedProduct();
        if (p == null) {
            return;
        }
        // getValue() returns Object; the spinner model holds Integer values (auto-unboxing to int)
        int quantity = (Integer) quantitySpinner.getValue();
        try {
            // Controller call: checks stock and that the user is a customer, then saves the cart row
            cartController.add(p, quantity);
            // "Added <quantity> x <product> to the cart"
            UI.info(this, "Đã thêm " + quantity + " x " + p.getName() + " vào giỏ hàng");
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** Opens the details dialog (prices, description, reviews) of the selected product. */
    private void showDetails() {
        Product p = selectedProduct();
        if (p != null) {
            new ProductDialog(frame, p).setVisible(true);
        }
    }
}
