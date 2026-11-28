package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Category;
import freshlink.database.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;

/** SQL for the tables categories and products. */
public class ProductDAO implements DAO<Product>, Searchable<Product> {

    // ===================== categories =====================

    /** All categories as a tree: each main category followed by its sub-categories. */
    public ArrayList<Category> getCategories() throws SQLException {
        String sql = "SELECT * FROM categories ORDER BY COALESCE(parent_id, category_id), parent_id NULLS FIRST, category_id";
        ArrayList<Category> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Integer parentId = (Integer) rs.getObject("parent_id");
                list.add(new Category(rs.getInt("category_id"), parentId, rs.getString("name")));
            }
        }
        return list;
    }

    public int addCategory(Integer parentId, String name) throws SQLException {
        String sql = "INSERT INTO categories (parent_id, name) VALUES (?, ?) RETURNING category_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, parentId, Types.INTEGER);
            ps.setString(2, name);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1);
        }
    }

    // ===================== products: read =====================

    @Override
    public Product findById(int id) throws SQLException {
        ArrayList<Product> list = query("SELECT * FROM products WHERE product_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /** All products, also the hidden ones (for the admin). */
    @Override
    public ArrayList<Product> findAll() throws SQLException {
        return query("SELECT * FROM products ORDER BY product_id", null);
    }

    /** Products of a category; for a main category also the products of its sub-categories. */
    public ArrayList<Product> findByCategory(int categoryId) throws SQLException {
        String sql = "SELECT * FROM products WHERE active AND (category_id = ? OR category_id IN "
                + "(SELECT category_id FROM categories WHERE parent_id = ?)) ORDER BY name";
        ArrayList<Product> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, categoryId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toProduct(rs));
            }
        }
        return list;
    }

    /** Products for sale whose name or origin contains the keyword. */
    @Override
    public ArrayList<Product> search(String keyword) throws SQLException {
        return search(keyword, 0, 0, Long.MAX_VALUE);
    }

    /**
     * Overloaded search with filters: categoryId 0 = every category,
     * the final price must be between minPrice and maxPrice.
     */
    public ArrayList<Product> search(String keyword, int categoryId, long minPrice, long maxPrice) throws SQLException {
        String sql = "SELECT * FROM products WHERE active AND (name ILIKE ? OR origin ILIKE ?) "
                + "AND COALESCE(sale_price, price) BETWEEN ? AND ? "
                + "AND (? = 0 OR category_id = ? OR category_id IN (SELECT category_id FROM categories WHERE parent_id = ?)) "
                + "ORDER BY name";
        String like = "%" + keyword.trim() + "%";
        ArrayList<Product> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setLong(3, minPrice);
            ps.setLong(4, maxPrice);
            ps.setInt(5, categoryId);
            ps.setInt(6, categoryId);
            ps.setInt(7, categoryId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toProduct(rs));
            }
        }
        return list;
    }

    /** "Khuyến mãi hot": products on sale, biggest discount first. */
    public ArrayList<Product> getSaleProducts() throws SQLException {
        return query("SELECT * FROM products WHERE active AND sale_price IS NOT NULL "
                + "ORDER BY (price - sale_price) * 1.0 / price DESC", null);
    }

    /** Products with at most this many left (for the admin's low-stock warning). */
    public ArrayList<Product> getLowStock(int limit) throws SQLException {
        return query("SELECT * FROM products WHERE stock <= ? ORDER BY stock, name", limit);
    }

    // ===================== products: write =====================

    public int insert(Product p) throws SQLException {
        String sql = "INSERT INTO products (category_id, name, unit, price, sale_price, stock, origin, description, "
                + "voucher_eligible, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING product_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setProduct(ps, p);
            ResultSet rs = ps.executeQuery();
            rs.next();
            int id = rs.getInt(1);
            p.setProductId(id);
            return id;
        }
    }

    public boolean update(Product p) throws SQLException {
        String sql = "UPDATE products SET category_id = ?, name = ?, unit = ?, price = ?, sale_price = ?, stock = ?, "
                + "origin = ?, description = ?, voucher_eligible = ?, active = ? WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setProduct(ps, p);
            ps.setInt(11, p.getProductId());
            return ps.executeUpdate() == 1;
        }
    }

    /** Adds (amount > 0) or removes (amount < 0) stock. Fails if the stock would become negative. */
    public boolean changeStock(int productId, int amount) throws SQLException {
        String sql = "UPDATE products SET stock = stock + ? WHERE product_id = ? AND stock + ? >= 0";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, amount);
            ps.setInt(2, productId);
            ps.setInt(3, amount);
            return ps.executeUpdate() == 1;
        }
    }

    /** Shows (true) or hides (false) a product in the shop. */
    public boolean setActive(int productId, boolean active) throws SQLException {
        String sql = "UPDATE products SET active = ? WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, productId);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== helpers =====================

    private ArrayList<Product> query(String sql, Object param) throws SQLException {
        ArrayList<Product> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setObject(1, param);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toProduct(rs));
            }
        }
        return list;
    }

    private static void setProduct(PreparedStatement ps, Product p) throws SQLException {
        ps.setInt(1, p.getCategoryId());
        ps.setString(2, p.getName());
        ps.setString(3, p.getUnit());
        ps.setLong(4, p.getPrice());
        ps.setObject(5, p.getSalePrice(), Types.BIGINT);
        ps.setInt(6, p.getStock());
        ps.setString(7, p.getOrigin());
        ps.setString(8, p.getDescription());
        ps.setBoolean(9, p.isVoucherEligible());
        ps.setBoolean(10, p.isActive());
    }

    private static Product toProduct(ResultSet rs) throws SQLException {
        Long salePrice = (Long) rs.getObject("sale_price");
        return new Product(rs.getInt("product_id"), rs.getInt("category_id"), rs.getString("name"),
                rs.getString("unit"), rs.getLong("price"), salePrice, rs.getInt("stock"), rs.getString("origin"),
                rs.getString("description"), rs.getBoolean("voucher_eligible"), rs.getBoolean("active"));
    }
}
