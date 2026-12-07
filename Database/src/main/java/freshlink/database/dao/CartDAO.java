package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.CartItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * SQL for the table cart_items. The cart is kept in the database, so it is still there after logout.
 *
 * Database tier (tier 3), DAO = Data Access Object: the only place where the SQL of the cart is
 * written. It is called by CartController (add, change, remove, show the cart) and indirectly by
 * OrderController at checkout. The Controller tier never writes SQL itself.
 *
 * Java concepts shown in every method:
 * - JDBC with PreparedStatement: the values are sent separately as "?" parameters, so a user can
 *   never inject SQL code (protection against SQL injection);
 * - try-with-resources: the Connection and the PreparedStatement are closed automatically,
 *   even when an exception happens;
 * - SQLException is not caught here but passed up ("throws") to the Controller, which turns it
 *   into a message for the user.
 */
public class CartDAO {

    /**
     * The lines of a customer's cart with the current price (sale price if there is one).
     *
     * @param userId the customer
     * @return one CartItem per product in the cart, sorted by product name
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<CartItem> getCart(int userId) throws SQLException {
        // JOIN cart_items with products to get the name, unit, stock and price of every line.
        // COALESCE(sale_price, price) = take the sale price, or the normal price when sale_price is NULL.
        String sql = "SELECT p.product_id, p.name, p.unit, COALESCE(p.sale_price, p.price) AS price, "
                + "c.quantity, p.stock, p.voucher_eligible FROM cart_items c "
                + "JOIN products p ON p.product_id = c.product_id WHERE c.user_id = ? ORDER BY p.name";
        ArrayList<CartItem> list = new ArrayList<>();
        // try-with-resources: connection and statement are closed at the end of the block
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);              // fills the "?" with the customer id
            ResultSet rs = ps.executeQuery();
            // one row of the result = one line of the cart -> one CartItem object
            while (rs.next()) {
                list.add(new CartItem(rs.getInt("product_id"), rs.getString("name"), rs.getString("unit"),
                        rs.getLong("price"), rs.getInt("quantity"), rs.getInt("stock"),
                        rs.getBoolean("voucher_eligible")));
            }
        }
        return list;
    }

    /**
     * Quantity of one product in the cart (0 if it is not in the cart).
     * CartController uses it to check that cart quantity + new quantity is not more than the stock.
     *
     * @param userId    the customer
     * @param productId the product
     * @return quantity in the cart, or 0
     * @throws SQLException if the database cannot be read
     */
    public int getQuantity(int userId, int productId) throws SQLException {
        // one row at most, because (user_id, product_id) is the primary key of cart_items
        String sql = "SELECT quantity FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ResultSet rs = ps.executeQuery();
            // a row was found -> its quantity; no row -> the product is not in the cart -> 0
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Adds a product; if it is already in the cart the quantities are added together.
     *
     * @param userId    the customer
     * @param productId the product
     * @param quantity  how many to add (already checked by CartController)
     * @throws SQLException if the database cannot be changed
     */
    public void addToCart(int userId, int productId, int quantity) throws SQLException {
        // "upsert" in one statement (PostgreSQL): INSERT a new line, but if the line for this
        // customer + product already exists (ON CONFLICT), UPDATE it instead and add the new
        // quantity (EXCLUDED = the row we tried to insert) to the old one.
        String sql = "INSERT INTO cart_items (user_id, product_id, quantity) VALUES (?, ?, ?) "
                + "ON CONFLICT (user_id, product_id) DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);
            ps.executeUpdate();   // executeUpdate is used for INSERT / UPDATE / DELETE
        }
    }

    /**
     * Sets a new quantity for one line of the cart (the + / - buttons of the cart screen).
     *
     * @param userId    the customer
     * @param productId the product
     * @param quantity  the new quantity (greater than 0)
     * @return true if the line existed and was changed
     * @throws SQLException if the database cannot be changed
     */
    public boolean setQuantity(int userId, int productId, int quantity) throws SQLException {
        String sql = "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, userId);
            ps.setInt(3, productId);
            // executeUpdate returns the number of changed rows: 1 = done, 0 = the line was not there
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Removes one product from the cart.
     *
     * @param userId    the customer
     * @param productId the product to remove
     * @return true if a line was deleted
     * @throws SQLException if the database cannot be changed
     */
    public boolean remove(int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            // 1 deleted row = success
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Empties the whole cart of a customer.
     * (At checkout OrderDAO empties the cart itself, inside its own transaction.)
     *
     * @param userId the customer
     * @throws SQLException if the database cannot be changed
     */
    public void clear(int userId) throws SQLException {
        // delete every line of this customer
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
