package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Recipe;
import freshlink.database.model.RecipeIngredient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * SQL for the tables recipes and recipe_ingredients ("Hôm nay ăn gì?" = "What should we eat today?").
 *
 * Database tier (tier 3), DAO (Data Access Object). Called by RecipeController (recipe screen,
 * "add all ingredients to cart") and ProductController (recipes that use a product).
 *
 * OOP concepts shown:
 * - implementing two interfaces at once: DAO&lt;Recipe&gt; (findById, findAll) and
 *   Searchable&lt;Recipe&gt; (search), with the generic type T = Recipe;
 * - @Override marks the methods required by the interfaces;
 * - a private helper (query) and a private static mapper (toRecipe) avoid repeating the same JDBC code.
 */
public class RecipeDAO implements DAO<Recipe>, Searchable<Recipe> {

    /**
     * From the interface DAO: one recipe by its id.
     *
     * @param id recipe_id
     * @return the recipe, or null if there is none
     * @throws SQLException if the database cannot be read
     */
    @Override
    public Recipe findById(int id) throws SQLException {
        ArrayList<Recipe> list = query("SELECT * FROM recipes WHERE recipe_id = ?", id);
        // empty list -> no such recipe -> null; otherwise the first (and only) row
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * From the interface DAO: all recipes sorted by title.
     *
     * @return all recipes
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<Recipe> findAll() throws SQLException {
        // null = this query has no "?" parameter
        return query("SELECT * FROM recipes ORDER BY title", null);
    }

    /**
     * From the interface Searchable: recipes whose title or description contains the keyword.
     *
     * @param keyword text typed in the search box
     * @return matching recipes
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<Recipe> search(String keyword) throws SQLException {
        // ILIKE = LIKE without caring about upper / lower case (PostgreSQL)
        String sql = "SELECT * FROM recipes WHERE title ILIKE ? OR description ILIKE ? ORDER BY title";
        // % = any text before and after, so "ca" finds "Canh chua cá"; the keyword is still sent
        // as a parameter, so SQL injection is not possible
        String like = "%" + keyword.trim() + "%";
        ArrayList<Recipe> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);   // for the title
            ps.setString(2, like);   // for the description
            ResultSet rs = ps.executeQuery();
            // every row -> one Recipe object
            while (rs.next()) {
                list.add(toRecipe(rs));
            }
        }
        return list;
    }

    /**
     * Recipes that use a product ("Món ngon với sản phẩm này" = "Dishes with this product"),
     * shown in the product details window.
     *
     * @param productId the product
     * @return recipes that have this product as an ingredient
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Recipe> findByProduct(int productId) throws SQLException {
        // sub-query: first find the recipe ids in recipe_ingredients, then load those recipes
        return query("SELECT * FROM recipes WHERE recipe_id IN "
                + "(SELECT recipe_id FROM recipe_ingredients WHERE product_id = ?) ORDER BY title", productId);
    }

    /**
     * The ingredients of one recipe, in the order they were entered.
     *
     * @param recipeId the recipe
     * @return its ingredients
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<RecipeIngredient> getIngredients(int recipeId) throws SQLException {
        String sql = "SELECT * FROM recipe_ingredients WHERE recipe_id = ? ORDER BY ingredient_id";
        ArrayList<RecipeIngredient> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipeId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                // getObject + cast to Integer keeps NULL as null (getInt would turn NULL into 0)
                list.add(new RecipeIngredient(rs.getString("name"), rs.getString("amount"),
                        (Integer) rs.getObject("product_id")));
            }
        }
        return list;
    }

    /**
     * Helper used by findById, findAll and findByProduct: runs a SELECT on recipes with at most
     * one parameter and turns every row into a Recipe.
     *
     * @param sql   the SELECT statement
     * @param param value for the one "?", or null if the statement has no "?"
     * @return the recipes found
     * @throws SQLException if the database cannot be read
     */
    private ArrayList<Recipe> query(String sql, Object param) throws SQLException {
        ArrayList<Recipe> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // only set the parameter when the statement has one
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

    /**
     * Mapping: the current row of the ResultSet -> a Recipe object (column name -> constructor parameter).
     *
     * @param rs result set positioned on a row
     * @return the recipe of that row
     * @throws SQLException if a column cannot be read
     */
    private static Recipe toRecipe(ResultSet rs) throws SQLException {
        return new Recipe(rs.getInt("recipe_id"), rs.getString("title"), rs.getString("description"),
                rs.getString("instructions"), rs.getInt("cook_time"), rs.getInt("servings"));
    }
}
