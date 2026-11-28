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

/** Details of one product: prices, description, reviews, recipes, add to cart, write a review. */
public class ProductDialog extends JDialog {

    private final ProductController productController = new ProductController();
    private final CartController cartController = new CartController();
    private final Product product;
    private final JTextArea reviewArea = new JTextArea(9, 50);
    private final JPanel reviewForm = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JRadioButton[] starButtons = new JRadioButton[5];
    private final JTextField commentField = new JTextField(25);

    public ProductDialog(JFrame owner, Product product) {
        super(owner, product.getName(), true);
        this.product = product;

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
        info.setBorder(UI.padding(12));
        JLabel name = UI.title(product.getName());
        info.add(name);
        JLabel price = new JLabel("<html><font size='5' color='#E8590C'><b>" + Format.money(product.getFinalPrice())
                + "</b></font> / " + product.getUnit()
                + (product.isOnSale() ? "  &nbsp;<s>" + Format.money(product.getPrice()) + "</s>  <font color='#D32F2F'>-"
                + product.getDiscountPercent() + "%</font>" : "") + "</html>");
        info.add(price);
        info.add(new JLabel("Xuất xứ: " + product.getOrigin() + "     Còn: "
                + (product.isInStock() ? product.getStock() + " " + product.getUnit() : "tạm hết hàng")));
        if (!product.isVoucherEligible()) {
            info.add(new JLabel("<html><font color='#D32F2F'>Sản phẩm giá sốc: không áp dụng mã giảm giá</font></html>"));
        }
        if (product.getDescription() != null) {
            info.add(new JLabel("<html>" + product.getDescription() + "</html>"));
        }

        reviewArea.setEditable(false);
        reviewArea.setLineWrap(true);
        reviewArea.setWrapStyleWord(true);
        JPanel reviews = new JPanel(new BorderLayout());
        reviews.setBorder(UI.titled("Đánh giá và món ngon"));
        reviews.add(UI.scroll(reviewArea), BorderLayout.CENTER);

        // review form: 5 radio buttons for the stars (only shown if the customer may review)
        ButtonGroup group = new ButtonGroup();
        reviewForm.add(UI.bold("Đánh giá của bạn:"));
        for (int i = 0; i < 5; i++) {
            starButtons[i] = new JRadioButton((i + 1) + "★");
            group.add(starButtons[i]);
            reviewForm.add(starButtons[i]);
        }
        starButtons[4].setSelected(true);
        reviewForm.add(commentField);
        JButton sendButton = UI.plainButton("Gửi");
        sendButton.addActionListener(e -> sendReview());
        reviewForm.add(sendButton);
        reviews.add(reviewForm, BorderLayout.SOUTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        JButton addButton = UI.button("Thêm vào giỏ");
        JButton closeButton = UI.plainButton("Đóng");
        addButton.addActionListener(e -> {
            try {
                cartController.add(product, (Integer) quantity.getValue());
                UI.info(this, "Đã thêm vào giỏ hàng");
            } catch (ShopException ex) {
                UI.error(this, ex);
            }
        });
        addButton.setEnabled(product.isInStock() && Session.getUser().canShop());
        closeButton.addActionListener(e -> dispose());
        buttons.add(new JLabel("Số lượng:"));
        buttons.add(quantity);
        buttons.add(addButton);
        buttons.add(closeButton);

        add(info, BorderLayout.NORTH);
        add(reviews, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        loadReviews();
        pack();
        setLocationRelativeTo(owner);
    }

    private void loadReviews() {
        try {
            ArrayList<Review> list = productController.getReviews(product);
            StringBuilder text = new StringBuilder();
            if (list.isEmpty()) {
                text.append("Chưa có đánh giá.\n");
            } else {
                text.append(String.format("Trung bình %.1f / 5 sao (%d đánh giá)%n%n",
                        productController.getAverageRating(product), list.size()));
                for (Review r : list) {
                    text.append(r.getStars()).append("  ").append(r.getReviewerName()).append("  ")
                            .append(Format.dateTime(r.getCreatedAt())).append('\n');
                    if (r.getComment() != null) {
                        text.append("   ").append(r.getComment()).append('\n');
                    }
                }
            }
            ArrayList<Recipe> recipes = productController.getRecipesWith(product);
            if (!recipes.isEmpty()) {
                text.append("\nMón ngon với sản phẩm này: ");
                for (int i = 0; i < recipes.size(); i++) {
                    text.append(i > 0 ? ", " : "").append(recipes.get(i).getTitle());
                }
                text.append('\n');
            }
            reviewArea.setText(text.toString());
            reviewArea.setCaretPosition(0);
            reviewForm.setVisible(productController.canReview(product));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void sendReview() {
        int stars = 0;
        for (int i = 0; i < 5; i++) {
            if (starButtons[i].isSelected()) {
                stars = i + 1;
            }
        }
        try {
            productController.addReview(product, stars, commentField.getText());
            UI.info(this, "Cảm ơn bạn đã đánh giá!");
            loadReviews();
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
