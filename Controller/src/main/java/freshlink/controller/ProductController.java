package freshlink.controller;

import freshlink.database.dao.ProductDAO;
import freshlink.database.dao.RecipeDAO;
import freshlink.database.dao.ReviewDAO;
import freshlink.database.model.Category;
import freshlink.database.model.Product;
import freshlink.database.model.Recipe;
import freshlink.database.model.Review;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * The catalogue: categories, product lists, search, hot deals, reviews.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Called by: ShopPanel ("Cửa hàng" = shop tab: category menu, search, hot deals),
 * ProductDialog (product details, reviews, recipes with this product), OrdersPanel
 * (open a product of an order to review it) and AdminProductPanel of the UI/UX tier.
 * Calls: ProductDAO (products, categories), ReviewDAO (reviews) and RecipeDAO (recipes)
 * of the Database tier.
 *
 * Browsing the catalogue needs no login (a guest can look); writing a review needs a
 * customer who has received the product.
 *
 * Java concepts shown: method overloading (four search methods, Lecture 4), encapsulation of
 * the DAOs, turning SQLException into ShopException.
 */
public class ProductController {

    /** Reads products and categories. */
    private final ProductDAO productDAO = new ProductDAO();
    /** Reads and writes product reviews. */
    private final ReviewDAO reviewDAO = new ReviewDAO();
    /** Reads the recipes that use a product. */
    private final RecipeDAO recipeDAO = new RecipeDAO();

    /**
     * All categories (main categories and their sub-categories) for the category menu.
     *
     * @return the list of categories
     * @throws ShopException no database
     */
    public ArrayList<Category> getCategories() throws ShopException {
        try {
            return productDAO.getCategories();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * "Khuyến mãi hot": the products on sale.
     *
     * @return the active products that have a sale price, biggest discount (in %) first
     * @throws ShopException no database
     */
    public ArrayList<Product> getHotDeals() throws ShopException {
        try {
            return productDAO.getSaleProducts();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The products of one category (clicked in the category menu).
     *
     * @param category the chosen category
     * @return the products of this category
     * @throws ShopException no database
     */
    public ArrayList<Product> getProducts(Category category) throws ShopException {
        try {
            return productDAO.findByCategory(category.getCategoryId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ---- overloaded search methods (Lecture 4): the parameters decide which one is called ----
    // The first three only fill in default values and call the fourth one, so the real
    // search is written only once.

    /**
     * Search by keyword in every category.
     *
     * @param keyword part of the product name
     * @return the matching products
     * @throws ShopException no database
     */
    public ArrayList<Product> search(String keyword) throws ShopException {
        // null = every category, 0 .. Long.MAX_VALUE = every price
        return search(keyword, null, 0, Long.MAX_VALUE);
    }

    /**
     * Search by keyword in one category.
     *
     * @param keyword  part of the product name
     * @param category the category to search in
     * @return the matching products
     * @throws ShopException no database
     */
    public ArrayList<Product> search(String keyword, Category category) throws ShopException {
        return search(keyword, category, 0, Long.MAX_VALUE);
    }

    /**
     * Search by price range.
     *
     * @param minPrice lowest price in VND
     * @param maxPrice highest price in VND
     * @return the products whose price is in the range
     * @throws ShopException minPrice is greater than maxPrice, or no database
     */
    public ArrayList<Product> search(long minPrice, long maxPrice) throws ShopException {
        // "" = no keyword (matches every name)
        return search("", null, minPrice, maxPrice);
    }

    /**
     * Search with all filters; category null = every category.
     *
     * @param keyword  part of the product name ("" = any name)
     * @param category the category, or null for every category
     * @param minPrice lowest price in VND
     * @param maxPrice highest price in VND
     * @return the matching products
     * @throws ShopException minPrice is greater than maxPrice, or no database
     */
    public ArrayList<Product> search(String keyword, Category category, long minPrice, long maxPrice)
            throws ShopException {
        // the price range must make sense
        // "Giá thấp nhất phải nhỏ hơn giá cao nhất" = "the lowest price must be smaller than the highest price"
        if (minPrice > maxPrice) {
            throw new ShopException("Giá thấp nhất phải nhỏ hơn giá cao nhất");
        }
        try {
            // the DAO uses categoryId 0 to mean "no category filter"
            int categoryId = (category == null) ? 0 : category.getCategoryId();
            // one SELECT with a PreparedStatement: name or origin ILIKE %keyword% (case does not matter),
            // final price (sale price if on sale) BETWEEN min AND max, and the category or its sub-categories
            return productDAO.search(keyword, categoryId, minPrice, maxPrice);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * One product, read fresh from the database.
     *
     * @param productId id of the product
     * @return the product, or null if there is none with this id
     * @throws ShopException no database
     */
    public Product getProduct(int productId) throws ShopException {
        try {
            return productDAO.findById(productId);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ---- reviews ----

    /**
     * The reviews of a product, shown in the product window.
     *
     * @param product the product
     * @return its reviews
     * @throws ShopException no database
     */
    public ArrayList<Review> getReviews(Product product) throws ShopException {
        try {
            return reviewDAO.getReviews(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The average number of stars of a product (calculated with AVG in SQL).
     *
     * @param product the product
     * @return the average rating (1-5), or 0 when there are no reviews yet (COALESCE in the SQL)
     * @throws ShopException no database
     */
    public double getAverageRating(Product product) throws ShopException {
        try {
            return reviewDAO.getAverageRating(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * True if the logged-in customer may review the product (received it, not reviewed yet).
     * The GUI uses it to show or hide the review box.
     *
     * @param product the product
     * @return true only for a customer who has a DELIVERED order with this product and no review of it yet
     * @throws ShopException no database
     */
    public boolean canReview(Product product) throws ShopException {
        // guests, admins and shippers cannot review (canShop() is true only for Customer)
        if (Session.getUser() == null || !Session.getUser().canShop()) {
            return false;
        }
        try {
            // one SQL query: EXISTS a delivered order with this product AND NOT EXISTS a review by this user
            return reviewDAO.canReview(Session.userId(), product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Saves a review of a product by the logged-in customer.
     *
     * @param product the product
     * @param rating  number of stars, 1 to 5
     * @param comment the text (may be blank)
     * @throws ShopException stars not 1-5, the customer may not review this product, or no database
     */
    public void addReview(Product product, int rating, String comment) throws ShopException {
        // "Vui lòng chọn từ 1 đến 5 sao" = "please choose 1 to 5 stars"
        if (rating < 1 || rating > 5) {
            throw new ShopException("Vui lòng chọn từ 1 đến 5 sao");
        }
        // business rule: only a received product, and only one review per customer and product
        // = "you can only review a product you have received and not reviewed yet"
        if (!canReview(product)) {
            throw new ShopException("Bạn chỉ đánh giá được sản phẩm đã nhận và chưa đánh giá");
        }
        try {
            // INSERT INTO reviews ...; a blank comment is stored as NULL.
            // The two nulls are the reviewer name (only needed when reading) and the date
            // (the database fills it in).
            reviewDAO.addReview(new Review(product.getProductId(), Session.userId(), null, rating,
                    comment.isBlank() ? null : comment.trim(), null));
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * "Món ngon với sản phẩm này": recipes that use the product.
     * ("Món ngon với sản phẩm này" = "tasty dishes with this product")
     *
     * @param product the product
     * @return the recipes that have this product as an ingredient
     * @throws ShopException no database
     */
    public ArrayList<Recipe> getRecipesWith(Product product) throws ShopException {
        try {
            return recipeDAO.findByProduct(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
