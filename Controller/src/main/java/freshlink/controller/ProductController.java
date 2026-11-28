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

/** The catalogue: categories, product lists, search, hot deals, reviews. */
public class ProductController {

    private final ProductDAO productDAO = new ProductDAO();
    private final ReviewDAO reviewDAO = new ReviewDAO();
    private final RecipeDAO recipeDAO = new RecipeDAO();

    public ArrayList<Category> getCategories() throws ShopException {
        try {
            return productDAO.getCategories();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** "Khuyến mãi hot": the products on sale. */
    public ArrayList<Product> getHotDeals() throws ShopException {
        try {
            return productDAO.getSaleProducts();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<Product> getProducts(Category category) throws ShopException {
        try {
            return productDAO.findByCategory(category.getCategoryId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ---- overloaded search methods (Lecture 4): the parameters decide which one is called ----

    /** Search by keyword in every category. */
    public ArrayList<Product> search(String keyword) throws ShopException {
        return search(keyword, null, 0, Long.MAX_VALUE);
    }

    /** Search by keyword in one category. */
    public ArrayList<Product> search(String keyword, Category category) throws ShopException {
        return search(keyword, category, 0, Long.MAX_VALUE);
    }

    /** Search by price range. */
    public ArrayList<Product> search(long minPrice, long maxPrice) throws ShopException {
        return search("", null, minPrice, maxPrice);
    }

    /** Search with all filters; category null = every category. */
    public ArrayList<Product> search(String keyword, Category category, long minPrice, long maxPrice)
            throws ShopException {
        if (minPrice > maxPrice) {
            throw new ShopException("Giá thấp nhất phải nhỏ hơn giá cao nhất");
        }
        try {
            int categoryId = (category == null) ? 0 : category.getCategoryId();
            return productDAO.search(keyword, categoryId, minPrice, maxPrice);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public Product getProduct(int productId) throws ShopException {
        try {
            return productDAO.findById(productId);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    // ---- reviews ----

    public ArrayList<Review> getReviews(Product product) throws ShopException {
        try {
            return reviewDAO.getReviews(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public double getAverageRating(Product product) throws ShopException {
        try {
            return reviewDAO.getAverageRating(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** True if the logged-in customer may review the product (received it, not reviewed yet). */
    public boolean canReview(Product product) throws ShopException {
        if (Session.getUser() == null || !Session.getUser().canShop()) {
            return false;
        }
        try {
            return reviewDAO.canReview(Session.userId(), product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void addReview(Product product, int rating, String comment) throws ShopException {
        if (rating < 1 || rating > 5) {
            throw new ShopException("Vui lòng chọn từ 1 đến 5 sao");
        }
        if (!canReview(product)) {
            throw new ShopException("Bạn chỉ đánh giá được sản phẩm đã nhận và chưa đánh giá");
        }
        try {
            reviewDAO.addReview(new Review(product.getProductId(), Session.userId(), null, rating,
                    comment.isBlank() ? null : comment.trim(), null));
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /** "Món ngon với sản phẩm này": recipes that use the product. */
    public ArrayList<Recipe> getRecipesWith(Product product) throws ShopException {
        try {
            return recipeDAO.findByProduct(product.getProductId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
