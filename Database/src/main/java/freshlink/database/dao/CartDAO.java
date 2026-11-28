package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.CartItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/** SQL for the table cart_items. The cart is kept in the database, so it is still there after logout. */
public class CartDAO {

    /** The lines of a customer's cart with the current price (sale price if there is one). */
    public ArrayList<CartItem> getCart(int userId) throws SQLException {
        String sql = "SELECT p.product_id, p.name, p.unit, COALESCE(p.sale_price, p.price) AS price, "
                + "c.quantity, p.stock, p.voucher_eligible FROM cart_items c "
                + "JOIN products p ON p.product_id = c.product_id WHERE c.user_id = ? ORDER BY p.name";
        ArrayList<CartItem> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new CartItem(rs.getInt("product_id"), rs.getString("name"), rs.getString("unit"),
                        rs.getLong("price"), rs.getInt("quantity"), rs.getInt("stock"),
                        rs.getBoolean("voucher_eligible")));
            }
        }
        return list;
    }

    /** Quantity of one product in the cart (0 if it is not in the cart). */
    public int getQuantity(int userId, int productId) throws SQLException {
        String sql = "SELECT quantity FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Adds a product; if it is already in the cart the quantities are added together. */
    public void addToCart(int userId, int productId, int quantity) throws SQLException {
        String sql = "INSERT INTO cart_items (user_id, product_id, quantity) VALUES (?, ?, ?) "
                + "ON CONFLICT (user_id, product_id) DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);
            ps.executeUpdate();
        }
    }

    public boolean setQuantity(int userId, int productId, int quantity) throws SQLException {
        String sql = "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, userId);
            ps.setInt(3, productId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean remove(int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            return ps.executeUpdate() == 1;
        }
    }

    public void clear(int userId) throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
