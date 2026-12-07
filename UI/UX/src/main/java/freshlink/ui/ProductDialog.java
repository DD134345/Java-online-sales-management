package freshlink.ui;

import freshlink.controller.CartController;
import freshlink.controller.Format;
import freshlink.controller.ProductController;
import freshlink.controller.Session;
import freshlink.controller.ShopException;
import freshlink.database.model.Product;
import freshlink.database.model.Recipe;
import freshlink.database.model.Review;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;

/**
 * Details of one product: prices, description, reviews, recipes, add to cart, write a review.
 *
 * <p>Tier: UI/UX tier (tier 1, the View) of the MVC 3-tier design. Opened from the
 * {@link ShopPanel} (button "Details &amp; reviews" or a double click). It shows the price
 * (and the old price crossed out when the product is on sale), origin, stock, description,
 * all reviews with the average star rating, and the recipes that use this product.
 * A customer can add the product to the cart here. The review form (1 to 5 stars + comment)
 * is only visible if the Controller says this customer may review the product
 * (they received it in a delivered order and have not reviewed it yet).</p>
 *
 * <p>Controllers used: {@code ProductController} (reviews, average rating, recipes,
 * canReview, addReview), {@code CartController} (add) and {@code Session} (who is logged in).</p>
 *
 * <p>Concepts shown: inheritance ({@code extends JDialog}), modal dialog, an array of
 * JRadioButtons in a ButtonGroup (only one can be selected), StringBuilder, String.format,
 * lambda listeners, GridLayout and BorderLayout.</p>
 */
public class ProductDialog extends JDialog {

    /** Controller for reviews and recipes. */
    private final ProductController productController = new ProductController();
    /** Controller for the cart. */
    private final CartController cartController = new CartController();
    /** The product shown in this dialog. */
    private final Product product;
    /** Read-only text area with the reviews and the recipes. */
    private final JTextArea reviewArea = new JTextArea(9, 50);
    /** The row for writing a review (hidden if the user may not review). */
    private final JPanel reviewForm = new JPanel(new FlowLayout(FlowLayout.LEFT));
    /** Five radio buttons for 1 to 5 stars. */
    private final JRadioButton[] starButtons = new JRadioButton[5];
    /** Comment of the review. */
    private final JTextField commentField = new JTextField(25);

    /**
     * Builds the dialog for one product.
     *
     * @param owner   the main window
     * @param product the product to show
     */
    public ProductDialog(JFrame owner, Product product) {
        // window title = product name; true = modal
        super(owner, product.getName(), true);
        this.product = product;

        // top part: one line per piece of information (GridLayout with 0 rows = as many as needed)
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
        info.setBorder(UI.padding(12));
        JLabel name = UI.title(product.getName());
        info.add(name);
        // Price line written in HTML: final price big and orange, "/ unit", and when on sale
        // the old price crossed out (<s>) and the discount in red
        JLabel price = new JLabel("<html><font size='5' color='#E8590C'><b>" + Format.money(product.getFinalPrice())
                + "</b></font> / " + product.getUnit()
                + (product.isOnSale() ? "  &nbsp;<s>" + Format.money(product.getPrice()) + "</s>  <font color='#D32F2F'>-"
                + product.getDiscountPercent() + "%</font>" : "") + "</html>");
        info.add(price);
        // "Xuất xứ" = "Origin", "Còn" = "In stock", "tạm hết hàng" = "temporarily out of stock"
        info.add(new JLabel("Xuất xứ: " + product.getOrigin() + "     Còn: "
                + (product.isInStock() ? product.getStock() + " " + product.getUnit() : "tạm hết hàng")));
        if (!product.isVoucherEligible()) {
            // "Shock-price product: vouchers do not apply"
            info.add(new JLabel("<html><font color='#D32F2F'>Sản phẩm giá sốc: không áp dụng mã giảm giá</font></html>"));
        }
        if (product.getDescription() != null) {
            // wrapped in <html> so a long description breaks into several lines
            info.add(new JLabel("<html>" + product.getDescription() + "</html>"));
        }

        // middle part: the reviews text (read only, long lines wrap at word ends)
        reviewArea.setEditable(false);
        reviewArea.setLineWrap(true);
        reviewArea.setWrapStyleWord(true);
        JPanel reviews = new JPanel(new BorderLayout());
        // "Đánh giá và món ngon" = "Reviews and recipes"
        reviews.setBorder(UI.titled("Đánh giá và món ngon"));
        reviews.add(UI.scroll(reviewArea), BorderLayout.CENTER);

        // review form: 5 radio buttons for the stars (only shown if the customer may review)
        // ButtonGroup makes the radio buttons exclusive: choosing one un-chooses the others
        ButtonGroup group = new ButtonGroup();
        // "Đánh giá của bạn" = "Your review"
        reviewForm.add(UI.bold("Đánh giá của bạn:"));
        for (int i = 0; i < 5; i++) {
            starButtons[i] = new JRadioButton((i + 1) + "★");
            group.add(starButtons[i]);
            reviewForm.add(starButtons[i]);
        }
        // 5 stars is selected at the start
        starButtons[4].setSelected(true);
        reviewForm.add(commentField);
        // "Gửi" = "Send"
        JButton sendButton = UI.plainButton("Gửi");
        sendButton.addActionListener(e -> sendReview());
        reviewForm.add(sendButton);
        reviews.add(reviewForm, BorderLayout.SOUTH);

        // bottom part: quantity, "Add to cart", "Close"
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        JButton addButton = UI.button("Thêm vào giỏ");
        JButton closeButton = UI.plainButton("Đóng");
        // Add to cart: Controller call; "Đã thêm vào giỏ hàng" = "Added to the cart"
        addButton.addActionListener(e -> {
            try {
                cartController.add(product, (Integer) quantity.getValue());
                UI.info(this, "Đã thêm vào giỏ hàng");
            } catch (ShopException ex) {
                UI.error(this, ex);
            }
        });
        // the button only works if the product is in stock and the user is a customer
        // (admins and shippers also see this dialog but cannot shop: canShop() is polymorphic)
        addButton.setEnabled(product.isInStock() && Session.getUser().canShop());
        closeButton.addActionListener(e -> dispose());
        // bottom row: "Số lượng" (quantity) spinner, add-to-cart and close buttons
        buttons.add(new JLabel("Số lượng:"));
        buttons.add(quantity);
        buttons.add(addButton);
        buttons.add(closeButton);

        // assemble the dialog: product info on top, reviews in the centre, buttons at the bottom;
        // then load the reviews, size the window to its content and centre it on the main window
        add(info, BorderLayout.NORTH);
        add(reviews, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        loadReviews();
        pack();
        setLocationRelativeTo(owner);
    }

    /** Loads the reviews and recipes from the Controller and writes them into the text area. */
    private void loadReviews() {
        try {
            // Controller call: all reviews of this product
            ArrayList<Review> list = productController.getReviews(product);
            // StringBuilder: builds a long text piece by piece without making many String objects
            StringBuilder text = new StringBuilder();
            if (list.isEmpty()) {
                // "No reviews yet."
                text.append("Chưa có đánh giá.\n");
            } else {
                // "Average x.x / 5 stars (n reviews)"; %n = new line
                text.append(String.format("Trung bình %.1f / 5 sao (%d đánh giá)%n%n",
                        productController.getAverageRating(product), list.size()));
                // one block per review: stars, name, date, then the comment on the next line
                for (Review r : list) {
                    text.append(r.getStars()).append("  ").append(r.getReviewerName()).append("  ")
                            .append(Format.dateTime(r.getCreatedAt())).append('\n');
                    if (r.getComment() != null) {
                        text.append("   ").append(r.getComment()).append('\n');
                    }
                }
            }
            // Controller call: recipes that use this product as an ingredient
            ArrayList<Recipe> recipes = productController.getRecipesWith(product);
            if (!recipes.isEmpty()) {
                // "Dishes with this product: a, b, c"
                text.append("\nMón ngon với sản phẩm này: ");
                for (int i = 0; i < recipes.size(); i++) {
                    text.append(i > 0 ? ", " : "").append(recipes.get(i).getTitle());
                }
                text.append('\n');
            }
            reviewArea.setText(text.toString());
            // scroll back to the top
            reviewArea.setCaretPosition(0);
            // Controller call: show the review form only if this customer may review the product
            reviewForm.setVisible(productController.canReview(product));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** "Send": saves the review with the selected number of stars and the comment. */
    private void sendReview() {
        // find which radio button is selected: button i means i + 1 stars
        int stars = 0;
        for (int i = 0; i < 5; i++) {
            if (starButtons[i].isSelected()) {
                stars = i + 1;
            }
        }
        try {
            // Controller call: checks the rules again and saves the review
            productController.addReview(product, stars, commentField.getText());
            // "Thank you for your review!"
            UI.info(this, "Cảm ơn bạn đã đánh giá!");
            // reload: the new review appears and the form is hidden (one review per product)
            loadReviews();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
