package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * SQL for the table reviews.
 *
 * Database tier (tier 3), DAO (Data Access Object). Called by ProductController: show the reviews
 * and the average rating of a product, check if the customer may review, and save a new review.
 * Every query is a PreparedStatement inside try-with-resources (see CartDAO for the explanation).
 */
public class ReviewDAO {

    /**
     * The reviews of a product, newest first, with the name of the reviewer.
     *
     * @param productId the product
     * @return list of reviews (empty if there is none)
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Review> getReviews(int productId) throws SQLException {
        // r.* = all columns of reviews; JOIN users to get the full name of the person who wrote it
        String sql = "SELECT r.*, u.full_name FROM reviews r JOIN users u ON u.user_id = r.user_id "
                + "WHERE r.product_id = ? ORDER BY r.created_at DESC";
        ArrayList<Review> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            // each row -> one Review object; the SQL TIMESTAMP becomes a Java LocalDateTime
            while (rs.next()) {
                list.add(new Review(rs.getInt("product_id"), rs.getInt("user_id"), rs.getString("full_name"),
                        rs.getInt("rating"), rs.getString("comment"), rs.getTimestamp("created_at").toLocalDateTime()));
            }
        }
        return list;
    }

    /**
     * Average number of stars (0 if there is no review yet).
     *
     * @param productId the product
     * @return the average, e.g. 4.5
     * @throws SQLException if the database cannot be read
     */
    public double getAverageRating(int productId) throws SQLException {
        // AVG gives NULL when there are no rows; COALESCE turns that NULL into 0
        String sql = "SELECT COALESCE(AVG(rating), 0) FROM reviews WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            rs.next();                 // an aggregate query always returns exactly one row
            return rs.getDouble(1);    // column 1 = the average
        }
    }

    /**
     * True if the customer received this product in a delivered order and has not reviewed it yet.
     * This is the rule "only buyers can review, and only once".
     *
     * @param userId    the customer
     * @param productId the product
     * @return true if the review form may be shown
     * @throws SQLException if the database cannot be read
     */
    public boolean canReview(int userId, int productId) throws SQLException {
        // Two sub-queries in one SELECT that returns a single true/false value:
        // EXISTS     -> there is a DELIVERED order of this customer that contains this product
        // NOT EXISTS -> there is no review of this customer for this product yet
        String sql = "SELECT EXISTS (SELECT 1 FROM orders o JOIN order_items oi ON oi.order_id = o.order_id "
                + "WHERE o.user_id = ? AND oi.product_id = ? AND o.status = 'DELIVERED') "
                + "AND NOT EXISTS (SELECT 1 FROM reviews WHERE user_id = ? AND product_id = ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // the same two values are needed twice (once per sub-query)
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, userId);
            ps.setInt(4, productId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getBoolean(1);
        }
    }

    /**
     * Saves a new review. created_at is filled by the database (DEFAULT NOW()).
     * The table has UNIQUE (product_id, user_id), so the database itself also stops a second review.
     *
     * @param review the new review (product, user, rating, comment)
     * @throws SQLException if the review cannot be saved
     */
    public void addReview(Review review) throws SQLException {
        String sql = "INSERT INTO reviews (product_id, user_id, rating, comment) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // take the values out of the Review object with its getters
            ps.setInt(1, review.getProductId());
            ps.setInt(2, review.getUserId());
            ps.setInt(3, review.getRating());
            ps.setString(4, review.getComment());
            ps.executeUpdate();
        }
    }
}
