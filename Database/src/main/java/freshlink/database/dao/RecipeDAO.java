package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Recipe;
import freshlink.database.model.RecipeIngredient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/** SQL for the tables recipes and recipe_ingredients ("Hôm nay ăn gì?"). */
public class RecipeDAO implements DAO<Recipe>, Searchable<Recipe> {

    @Override
    public Recipe findById(int id) throws SQLException {
        ArrayList<Recipe> list = query("SELECT * FROM recipes WHERE recipe_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public ArrayList<Recipe> findAll() throws SQLException {
        return query("SELECT * FROM recipes ORDER BY title", null);
    }

    /** Recipes whose title or description contains the keyword. */
    @Override
    public ArrayList<Recipe> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM recipes WHERE title ILIKE ? OR description ILIKE ? ORDER BY title";
        String like = "%" + keyword.trim() + "%";
        ArrayList<Recipe> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toRecipe(rs));
            }
        }
        return list;
    }

    /** Recipes that use a product ("Món ngon với sản phẩm này"). */
    public ArrayList<Recipe> findByProduct(int productId) throws SQLException {
        return query("SELECT * FROM recipes WHERE recipe_id IN "
                + "(SELECT recipe_id FROM recipe_ingredients WHERE product_id = ?) ORDER BY title", productId);
    }

    public ArrayList<RecipeIngredient> getIngredients(int recipeId) throws SQLException {
        String sql = "SELECT * FROM recipe_ingredients WHERE recipe_id = ? ORDER BY ingredient_id";
        ArrayList<RecipeIngredient> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipeId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new RecipeIngredient(rs.getString("name"), rs.getString("amount"),
                        (Integer) rs.getObject("product_id")));
            }
        }
        return list;
    }

    private ArrayList<Recipe> query(String sql, Object param) throws SQLException {
        ArrayList<Recipe> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setObject(1, param);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toRecipe(rs));
            }
        }
        return list;
    }

    private static Recipe toRecipe(ResultSet rs) throws SQLException {
        return new Recipe(rs.getInt("recipe_id"), rs.getString("title"), rs.getString("description"),
                rs.getString("instructions"), rs.getInt("cook_time"), rs.getInt("servings"));
    }
}
