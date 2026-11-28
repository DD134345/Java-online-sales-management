package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/** SQL for the table reviews. */
public class ReviewDAO {

    /** The reviews of a product, newest first, with the name of the reviewer. */
    public ArrayList<Review> getReviews(int productId) throws SQLException {
        String sql = "SELECT r.*, u.full_name FROM reviews r JOIN users u ON u.user_id = r.user_id "
                + "WHERE r.product_id = ? ORDER BY r.created_at DESC";
        ArrayList<Review> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Review(rs.getInt("product_id"), rs.getInt("user_id"), rs.getString("full_name"),
                        rs.getInt("rating"), rs.getString("comment"), rs.getTimestamp("created_at").toLocalDateTime()));
            }
        }
        return list;
    }

    /** Average number of stars (0 if there is no review yet). */
    public double getAverageRating(int productId) throws SQLException {
        String sql = "SELECT COALESCE(AVG(rating), 0) FROM reviews WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getDouble(1);
        }
    }

    /** True if the customer received this product in a delivered order and has not reviewed it yet. */
    public boolean canReview(int userId, int productId) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM orders o JOIN order_items oi ON oi.order_id = o.order_id "
                + "WHERE o.user_id = ? AND oi.product_id = ? AND o.status = 'DELIVERED') "
                + "AND NOT EXISTS (SELECT 1 FROM reviews WHERE user_id = ? AND product_id = ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, userId);
            ps.setInt(4, productId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getBoolean(1);
        }
    }

    public void addReview(Review review) throws SQLException {
        String sql = "INSERT INTO reviews (product_id, user_id, rating, comment) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, review.getProductId());
            ps.setInt(2, review.getUserId());
            ps.setInt(3, review.getRating());
            ps.setString(4, review.getComment());
            ps.executeUpdate();
        }
    }
}
